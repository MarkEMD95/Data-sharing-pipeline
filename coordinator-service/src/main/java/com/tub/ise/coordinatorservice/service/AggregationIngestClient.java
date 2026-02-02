package com.tub.ise.coordinatorservice.service;

import com.tub.ise.commondtos.ServiceRequest;
import com.tub.ise.coordinatorservice.config.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "aggregation-ingest-service",
        url = "${service.aggregation.ingest.url}",
        configuration = FeignConfig.class
)
public interface AggregationIngestClient {

    @PostMapping("/ingest")
    void ingest(@RequestBody ServiceRequest request);

    @PostMapping("/ingest-flaky")
    void ingestFlaky(@RequestBody ServiceRequest request);

    @PostMapping("/ingest-slow")
    void ingestSlow(@RequestBody ServiceRequest request);

    @PostMapping("/ingest-block")
    void ingestBlock(@RequestBody ServiceRequest request);
}
