package com.tub.ise.job;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tub.ise.event.AggregationEvent;
import com.tub.ise.view.BatchViewStore;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class BatchAggregateJob {

    private final BatchViewStore batchViewStore;
    private final ObjectMapper mapper;

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${aggregation.kafka.topic:aggregation-events}")
    private String topic;

    // Unique group so batch replay doesn't interfere with stream consumers
    @Value("${batch.kafka.group-id:aggregation-batch-recompute}")
    private String groupId;

    @Value("${batch.recompute.ms:60000}")
    private long recomputeMs;

    // Poll settings (safe defaults)
    @Value("${batch.kafka.poll.ms:1000}")
    private long pollMs;

    @Value("${batch.kafka.max.empty.polls:3}")
    private int maxEmptyPolls;

    public BatchAggregateJob(BatchViewStore batchViewStore, ObjectMapper mapper) {
        this.batchViewStore = batchViewStore;
        this.mapper = mapper;
    }

    @Scheduled(fixedDelayString = "${batch.recompute.ms:60000}")
    public void recompute() {
        KafkaConsumer<String, String> consumer = null;

        try {
            consumer = new KafkaConsumer<>(consumerProps());

            // 1) Subscribe and get partitions
            consumer.subscribe(Collections.singletonList(topic));
            ConsumerRecords<String, String> first = consumer.poll(Duration.ofMillis(pollMs)); // trigger assignment

            Set<TopicPartition> partitions = consumer.assignment();
            if (partitions.isEmpty()) {
                // No partitions assigned yet; poll again briefly
                consumer.poll(Duration.ofMillis(pollMs));
                partitions = consumer.assignment();
            }
            if (partitions.isEmpty()) {
                System.out.println("[batch] No partitions assigned; skipping recompute");
                return;
            }

            // 2) Seek to beginning for full replay
            consumer.seekToBeginning(partitions);

            // 3) Determine end offsets so we know when replay is done
            Map<TopicPartition, Long> endOffsets = consumer.endOffsets(partitions);

            // 4) Aggregate state: configKey -> groupVal -> stats
            Map<ConfigKey, Map<Object, Stats>> acc = new LinkedHashMap<>();

            int emptyPolls = 0;
            while (true) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(pollMs));

                if (records.isEmpty()) {
                    emptyPolls++;
                } else {
                    emptyPolls = 0;
                }

                for (ConsumerRecord<String, String> r : records) {
                    AggregationEvent event;
                    try {
                        event = mapper.readValue(r.value(), AggregationEvent.class);
                    } catch (Exception ex) {
                        // skip malformed event; don't fail batch job
                        System.err.println("[batch] Failed to parse event: " + ex.getMessage());
                        continue;
                    }

                    Map<String, Object> config = event.getConfig();
                    Map<String, Object> item = event.getItem();
                    if (config == null || item == null) continue;

                    String groupBy = (String) config.get("group_by");
                    String operation = ((String) config.get("operation")).toLowerCase();
                    String field = (String) config.get("field");

                    if (groupBy == null || operation == null || field == null) continue;

                    Object groupVal = item.get(groupBy);
                    if (groupVal == null) continue;

                    ConfigKey ck = new ConfigKey(groupBy, operation, field);

                    acc.computeIfAbsent(ck, k -> new LinkedHashMap<>());
                    Map<Object, Stats> groups = acc.get(ck);

                    groups.compute(groupVal, (gv, st) -> {
                        if (st == null) st = new Stats();
                        st.count++;

                        // only numeric operations need numeric extraction
                        if (!"count".equals(operation)) {
                            Object raw = item.get(field);
                            if (raw instanceof Number n) {
                                double v = n.doubleValue();
                                st.sum += v;
                                st.min = Math.min(st.min, v);
                                st.max = Math.max(st.max, v);
                            }
                        }
                        return st;
                    });
                }

                // 5) Stop condition: we have reached end offsets AND polls are empty a few times
                if (emptyPolls >= maxEmptyPolls && reachedEnd(consumer, partitions, endOffsets)) {
                    break;
                }
            }

            // 6) Convert accumulated stats into batch view rows and replace the store per config
            for (Map.Entry<ConfigKey, Map<Object, Stats>> entry : acc.entrySet()) {
                ConfigKey ck = entry.getKey();
                Map<Object, Stats> groups = entry.getValue();

                Map<String, Object> config = new LinkedHashMap<>();
                config.put("group_by", ck.groupBy);
                config.put("operation", ck.operation);
                config.put("field", ck.field);

                List<Map<String, Object>> rows = toRows(ck, groups);
                batchViewStore.replaceView(config, rows);
            }

            System.out.println("[batch] Recompute finished. Views updated for " + acc.size() + " config(s).");

        } finally {
            if (consumer != null) consumer.close();
        }
    }

    private Properties consumerProps() {
        Properties p = new Properties();
        p.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        p.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);

        // Important for batch replay determinism
        p.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
        p.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        p.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        p.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());

        // Safety: keep polls bounded
        p.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, "1000");

        return p;
    }

    private boolean reachedEnd(KafkaConsumer<String, String> consumer,
                               Set<TopicPartition> partitions,
                               Map<TopicPartition, Long> endOffsets) {

        for (TopicPartition tp : partitions) {
            long pos = consumer.position(tp);
            long end = endOffsets.getOrDefault(tp, 0L);
            // endOffsets is "next offset" after last record
            if (pos < end) return false;
        }
        return true;
    }

    private List<Map<String, Object>> toRows(ConfigKey ck, Map<Object, Stats> groups) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<Object, Stats> e : groups.entrySet()) {
            Object groupVal = e.getKey();
            Stats st = e.getValue();

            Map<String, Object> row = new LinkedHashMap<>();
            row.put(ck.groupBy, groupVal);

            // Provide stats so serving can compute final operation (incl. average)
            row.put("count_" + ck.field, st.count);
            row.put("sum_" + ck.field, st.sum);
            row.put("min_" + ck.field, st.min == Double.POSITIVE_INFINITY ? null : st.min);
            row.put("max_" + ck.field, st.max == Double.NEGATIVE_INFINITY ? null : st.max);

            out.add(row);
        }
        return out;
    }

    private static final class Stats {
        long count = 0;
        double sum = 0.0;
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
    }

    private static final class ConfigKey {
        final String groupBy;
        final String operation;
        final String field;

        ConfigKey(String groupBy, String operation, String field) {
            this.groupBy = groupBy;
            this.operation = operation;
            this.field = field;
        }

        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ConfigKey)) return false;
            ConfigKey that = (ConfigKey) o;
            return Objects.equals(groupBy, that.groupBy)
                    && Objects.equals(operation, that.operation)
                    && Objects.equals(field, that.field);
        }

        @Override public int hashCode() {
            return Objects.hash(groupBy, operation, field);
        }
    }
}
