package com.tub.ise.view;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class BatchViewController {

    private final BatchViewStore store;

    public BatchViewController(BatchViewStore store) {
        this.store = store;
    }

    @PostMapping("/batch-view")
    public List<Map<String, Object>> batchView(@RequestBody Map<String, Object> config) {
        return store.readView(config);
    }
}
