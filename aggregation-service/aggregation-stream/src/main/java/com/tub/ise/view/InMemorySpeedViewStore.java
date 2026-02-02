package com.tub.ise.view;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemorySpeedViewStore implements SpeedViewStore {

    private final Map<String, Map<Object, Stats>> views = new ConcurrentHashMap<>();

    @Override
    public void update(Map<String, Object> config, Map<String, Object> item) {
        String groupBy = (String) config.get("group_by");
        String operation = ((String) config.get("operation")).toLowerCase();
        String field = (String) config.get("field");

        String key = configKey(groupBy, operation, field);
        Object groupValue = item.get(groupBy);

        views.computeIfAbsent(key, k -> new ConcurrentHashMap<>());
        Map<Object, Stats> groupMap = views.get(key);

        groupMap.compute(groupValue, (gv, stats) -> {
            if (stats == null) stats = new Stats();
            stats.count++;

            if (!"count".equals(operation)) {
                Object raw = item.get(field);
                if (raw instanceof Number) {
                    double v = ((Number) raw).doubleValue();
                    stats.sum += v;
                    stats.min = Math.min(stats.min, v);
                    stats.max = Math.max(stats.max, v);
                }
            }
            return stats;
        });
    }

    @Override
    public List<Map<String, Object>> readView(Map<String, Object> config) {
        String groupBy = (String) config.get("group_by");
        String operation = ((String) config.get("operation")).toLowerCase();
        String field = (String) config.get("field");

        String key = configKey(groupBy, operation, field);

        Map<Object, Stats> groupMap = views.getOrDefault(key, Collections.emptyMap());
        List<Map<String, Object>> out = new ArrayList<>();

        for (Map.Entry<Object, Stats> e : groupMap.entrySet()) {
            Object groupValue = e.getKey();
            Stats stats = e.getValue();

            // For merge correctness, ALWAYS return count + sum/min/max when available.
            // Serving layer can compute the final "operation_field".
            Map<String, Object> row = new LinkedHashMap<>();
            row.put(groupBy, groupValue);
            row.put("count_" + field, stats.count);
            row.put("sum_" + field, stats.sum);
            row.put("min_" + field, stats.min == Double.POSITIVE_INFINITY ? null : stats.min);
            row.put("max_" + field, stats.max == Double.NEGATIVE_INFINITY ? null : stats.max);

            out.add(row);
        }
        return out;
    }

    private String configKey(String groupBy, String operation, String field) {
        // operation not strictly needed in key if you always return stats, but included for clarity
        return groupBy + "|" + operation + "|" + field;
    }

    private static class Stats {
        long count = 0;
        double sum = 0.0;
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
    }
}
