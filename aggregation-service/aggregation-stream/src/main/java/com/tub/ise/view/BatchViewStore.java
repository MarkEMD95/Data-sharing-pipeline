package com.tub.ise.view;

import java.util.List;
import java.util.Map;

public interface BatchViewStore {
    void replaceView(Map<String, Object> config, List<Map<String, Object>> batchRows);
    List<Map<String, Object>> readView(Map<String, Object> config);
}
