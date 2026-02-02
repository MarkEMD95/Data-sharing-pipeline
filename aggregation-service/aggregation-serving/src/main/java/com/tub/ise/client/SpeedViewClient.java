package com.tub.ise.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

@FeignClient(name = "speed-view", url = "${service.stream.url}")
public interface SpeedViewClient {
    @PostMapping("/speed-view")
    List<Map<String, Object>> speedView(@RequestBody Map<String, Object> config);
}
