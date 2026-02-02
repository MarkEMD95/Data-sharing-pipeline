package com.tub.ise.producer;

import com.tub.ise.event.AggregationEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class AggregationKafkaProducer {

    private static final Logger log = LoggerFactory.getLogger(AggregationKafkaProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper mapper;

    @Value("${aggregation.kafka.topic:aggregation-events}")
    private String topic;

    public AggregationKafkaProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper mapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.mapper = mapper;
    }

    public void send(AggregationEvent event) {
        try {
            String payload = mapper.writeValueAsString(event);
            kafkaTemplate.send(topic, event.getEventId(), payload);
            log.debug("Published event {} to topic {}", event.getEventId(), topic);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize AggregationEvent", e);
        }
    }
}
