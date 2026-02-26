package com.tub.ise.view;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryBatchViewStore implements BatchViewStore {

    private final Map<String, List<Map<String, Object>>> views = new ConcurrentHashMap<>();

    @Override
    public void replaceView(Map<String, Object> config, List<Map<String, Object>> batchRows) {
        String key = key(config);
        views.put(key, batchRows);
    }

    @Override
    public List<Map<String, Object>> readView(Map<String, Object> config) {
        return views.getOrDefault(key(config), Collections.emptyList());
    }

    private String key(Map<String, Object> config) {
        return config.get("group_by") + "|" + ((String) config.get("operation")).toLowerCase() + "|" + config.get("field");
    }
}
