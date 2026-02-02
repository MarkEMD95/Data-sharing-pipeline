package com.tub.ise.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

@FeignClient(name = "batch-view", url = "${service.batch.url}")
public interface BatchViewClient {
    @PostMapping("/batch-view")
    List<Map<String, Object>> batchView(@RequestBody Map<String, Object> config);
}
