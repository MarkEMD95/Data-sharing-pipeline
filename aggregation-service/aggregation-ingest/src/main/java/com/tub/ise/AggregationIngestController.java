package com.tub.ise;

import com.tub.ise.event.AggregationEvent;
import com.tub.ise.producer.AggregationKafkaProducer;
import com.tub.ise.commondtos.ServiceRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class AggregationIngestController {

    private final AggregationKafkaProducer producer;

    public AggregationIngestController(AggregationKafkaProducer producer) {
        this.producer = producer;
    }

    @PostMapping("/ingest")
    public ResponseEntity<Void> ingest(@RequestBody ServiceRequest request) {

        long now = System.currentTimeMillis();

        request.getData().forEach(item -> {
            AggregationEvent event = new AggregationEvent(
                    1,                              // eventVersion
                    UUID.randomUUID().toString(),   // eventId
                    now,                            // event timestamp
                    request.getConfig(),            // aggregation config
                    item                            // single data item
            );
            producer.send(event);
        });

        // fire-and-forget
        return ResponseEntity.accepted().build();
    }

       @PostMapping("/ingest-flaky")
    public ResponseEntity<Void> ingestFlaky(@RequestBody ServiceRequest request) {

        long now = System.currentTimeMillis();

        request.getData().forEach(item -> {
            AggregationEvent event = new AggregationEvent(
                    1,                              // eventVersion
                    UUID.randomUUID().toString(),   // eventId
                    now,                            // event timestamp
                    request.getConfig(),            // aggregation config
                    item                            // single data item
            );
            producer.send(event);
        });

        // fire-and-forget
        return ResponseEntity.accepted().build();
    }

       @PostMapping("/ingest-slow")
    public ResponseEntity<Void> ingestSlow(@RequestBody ServiceRequest request) {

        long now = System.currentTimeMillis();

        request.getData().forEach(item -> {
            AggregationEvent event = new AggregationEvent(
                    1,                              // eventVersion
                    UUID.randomUUID().toString(),   // eventId
                    now,                            // event timestamp
                    request.getConfig(),            // aggregation config
                    item                            // single data item
            );
            producer.send(event);
        });

        // fire-and-forget
        return ResponseEntity.accepted().build();
    }

       @PostMapping("/ingest-block")
    public ResponseEntity<Void> ingestBlock(@RequestBody ServiceRequest request) {

        long now = System.currentTimeMillis();

        request.getData().forEach(item -> {
            AggregationEvent event = new AggregationEvent(
                    1,                              // eventVersion
                    UUID.randomUUID().toString(),   // eventId
                    now,                            // event timestamp
                    request.getConfig(),            // aggregation config
                    item                            // single data item
            );
            producer.send(event);
        });

        // fire-and-forget
        return ResponseEntity.accepted().build();
    }
}