package com.tub.ise.coordinatorservice.service;

import com.tub.ise.commondtos.ServiceRequest;
import com.tub.ise.commondtos.ServiceResponse;
import com.tub.ise.coordinatorservice.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "aggregation-serving-service",
        url = "${service.aggregation.serving.url}",
        configuration = FeignConfig.class
)
public interface AggregationServingClient {

    @PostMapping("/aggregate")
    ServiceResponse aggregate(@RequestBody ServiceRequest request);
}
