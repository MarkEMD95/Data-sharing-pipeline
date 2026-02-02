package com.tub.ise.view;

import java.util.List;
import java.util.Map;

public interface SpeedViewStore {
    void update(Map<String, Object> config, Map<String, Object> item);
    List<Map<String, Object>> readView(Map<String, Object> config);
}
