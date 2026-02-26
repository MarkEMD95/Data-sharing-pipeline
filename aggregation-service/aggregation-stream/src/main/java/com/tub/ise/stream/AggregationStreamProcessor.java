package com.tub.ise.stream;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tub.ise.event.AggregationEvent;
import com.tub.ise.view.SpeedViewStore;
import com.tub.ise.view.BatchViewStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class AggregationStreamProcessor {

    private static final Logger log = LoggerFactory.getLogger(AggregationStreamProcessor.class);

    private final ObjectMapper objectMapper;
    private final SpeedViewStore speedViewStore;


    private final String mode;

    public AggregationStreamProcessor(
            ObjectMapper objectMapper,
            SpeedViewStore speedViewStore,
            @Value("${aggregation.architecture.mode:lambda}") String mode
    ) {
        this.objectMapper = objectMapper;
        this.speedViewStore = speedViewStore;
        this.mode = mode == null ? "kappa" : mode.trim().toLowerCase();
    }

    @KafkaListener(
            topics = "${aggregation.kafka.topic:aggregation-events}",
            groupId = "${aggregation.kafka.group-id:aggregation-stream}"
    )
    public void consume(String message) {
        try {
            AggregationEvent event = objectMapper.readValue(message, AggregationEvent.class);

            if (event == null) {
                log.warn("Received null event (parsed). Skipping.");
                return;
            }

            Map<String, Object> item = event.getItem();
            if (item == null || item.isEmpty()) {
                log.warn("Event has no item. eventId={}", event.getEventId());
                return;
            }

            Map<String, Object> config = event.getConfig();
            if (!isValidConfig(config)) {
                log.warn("Invalid config in event. eventId={} config={}", event.getEventId(), config);
                return;
            }
            speedViewStore.update(config, item);

            log.debug("Processed event. mode={} eventId={} ts={}", mode, event.getEventId(), event.getTimestamp());

        } catch (Exception e) {
            // keep consumer alive
            log.error("Failed to parse/process AggregationEvent: {}", e.getMessage());
        }
    }

    private boolean isValidConfig(Map<String, Object> config) {
        if (config == null) return false;

        Object gb = config.get("group_by");
        Object op = config.get("operation");
        Object field = config.get("field");

        if (!(gb instanceof String) || ((String) gb).isBlank()) return false;
        if (!(op instanceof String) || ((String) op).isBlank()) return false;
        if (!(field instanceof String) || ((String) field).isBlank()) return false;

        String operation = ((String) op).trim().toLowerCase(Locale.ROOT);
        return operation.equals("count")
                || operation.equals("sum")
                || operation.equals("average")
                || operation.equals("min")
                || operation.equals("max");
    }
}
