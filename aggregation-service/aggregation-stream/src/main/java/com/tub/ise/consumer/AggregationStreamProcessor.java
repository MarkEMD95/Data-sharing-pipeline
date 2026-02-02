package com.tub.ise.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tub.ise.event.AggregationEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AggregationStreamProcessor {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(
        topics = "aggregation-events",
        groupId = "aggregation-stream"
    )
    public void consume(String message) {

        try {
            AggregationEvent event =
                    objectMapper.readValue(message, AggregationEvent.class);

            // --- For now: just observe the event structure ---
            System.out.println(
                "Speed-layer event received | eventId=" + event.getEventId()
                + " | config=" + event.getConfig()
                + " | item=" + event.getItem()
            );

            // Next step:
            // update speed-view aggregation state

        } catch (Exception e) {
            // Very important: do NOT crash the consumer
            System.err.println("Failed to parse AggregationEvent: " + e.getMessage());
        }
    }
}
