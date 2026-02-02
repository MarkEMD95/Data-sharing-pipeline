package com.tub.ise.service;

import com.tub.ise.client.BatchViewClient;
import com.tub.ise.client.SpeedViewClient;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ServingService {

    private final SpeedViewClient speedClient;
    private final BatchViewClient batchClient;

    public ServingService(SpeedViewClient speedClient, BatchViewClient batchClient) {
        this.speedClient = speedClient;
        this.batchClient = batchClient;
    }

    public List<Map<String, Object>> aggregateFromViews(Map<String, Object> config) {
        String groupBy = (String) config.get("group_by");
        String operation = ((String) config.get("operation")).toLowerCase();
        String field = (String) config.get("field");

        List<Map<String, Object>> speedRows = speedClient.speedView(config);
        List<Map<String, Object>> batchRows = batchClient.batchView(config);

        // Merge by group value
        Map<Object, Stats> merged = new LinkedHashMap<>();

        mergeRowsIntoStats(merged, batchRows, groupBy, field);
        mergeRowsIntoStats(merged, speedRows, groupBy, field);

        // Emit final rows
        List<Map<String, Object>> out = new ArrayList<>();
        String resultKey = operation + "_" + field;

        for (Map.Entry<Object, Stats> e : merged.entrySet()) {
            Object groupVal = e.getKey();
            Stats s = e.getValue();

            Map<String, Object> row = new LinkedHashMap<>();
            row.put(groupBy, groupVal);

            switch (operation) {
                case "count" -> row.put(resultKey, s.count);
                case "sum" -> row.put(resultKey, s.sum);
                case "min" -> row.put(resultKey, s.hasMin ? s.min : null);
                case "max" -> row.put(resultKey, s.hasMax ? s.max : null);
                case "average" -> {
                    // Average needs sum+count for correctness
                    row.put(resultKey, s.count == 0 ? 0.0 : (s.sum / (double) s.count));
                }
                default -> throw new IllegalArgumentException("Unsupported operation: " + operation);
            }

            out.add(row);
        }
        return out;
    }

    private void mergeRowsIntoStats(Map<Object, Stats> merged,
                                   List<Map<String, Object>> rows,
                                   String groupBy,
                                   String field) {

        for (Map<String, Object> r : rows) {
            Object groupVal = r.get(groupBy);
            if (groupVal == null) continue;

            Stats s = merged.computeIfAbsent(groupVal, k -> new Stats());

            s.count += toLong(r.get("count_" + field));
            s.sum += toDouble(r.get("sum_" + field));

            Double minV = toNullableDouble(r.get("min_" + field));
            if (minV != null) {
                s.min = s.hasMin ? Math.min(s.min, minV) : minV;
                s.hasMin = true;
            }

            Double maxV = toNullableDouble(r.get("max_" + field));
            if (maxV != null) {
                s.max = s.hasMax ? Math.max(s.max, maxV) : maxV;
                s.hasMax = true;
            }
        }
    }

    private static long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString());
    }

    private static double toDouble(Object o) {
        if (o == null) return 0.0;
        if (o instanceof Number n) return n.doubleValue();
        return Double.parseDouble(o.toString());
    }

    private static Double toNullableDouble(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.doubleValue();
        String s = o.toString();
        if (s.isBlank()) return null;
        return Double.parseDouble(s);
    }

    private static class Stats {
        long count = 0;
        double sum = 0.0;

        boolean hasMin = false;
        double min;

        boolean hasMax = false;
        double max;
    }
}
