package com.tub.ise;

import com.tub.ise.commondtos.BatchRequest;
import com.tub.ise.commondtos.BatchResponse;
import com.tub.ise.service.AggregationBatchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AggregationBatchController {

    private final AggregationBatchService batchService;

    public AggregationBatchController(AggregationBatchService batchService) {
        this.batchService = batchService;
    }

    /**
     * Accepts a BatchRequest containing:
     *   - filePath: absolute path to an existing JSON file on the shared filesystem
     *   - config:   aggregation config (group_by, operation, field)
     *   - metadata: optional pipeline tracking fields
     *
     * Returns a BatchResponse containing:
     *   - inputFilePath:    the file that was read
     *   - outputFilePath:   where the aggregated result JSON was written
     *   - results:          the aggregated data rows
     *   - inputRecordCount: raw record count from the input file
     *   - outputRecordCount: number of aggregated groups produced
     *   - status:           SUCCESS or ERROR
     *   - errorMessage:     populated only on ERROR
     */
    @PostMapping("/batch")
    public ResponseEntity<BatchResponse> processBatch(@RequestBody BatchRequest request) {
        BatchResponse response = batchService.process(request);

        if ("ERROR".equals(response.getStatus())) {
            return ResponseEntity.badRequest().body(response);
        }

        return ResponseEntity.ok(response);
    }
}
