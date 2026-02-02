package com.tub.ise.view;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class SpeedViewController {

    private final SpeedViewStore store;

    public SpeedViewController(SpeedViewStore store) {
        this.store = store;
    }

    @PostMapping("/speed-view")
    public List<Map<String, Object>> speedView(@RequestBody Map<String, Object> config) {
        return store.readView(config);
    }
}
