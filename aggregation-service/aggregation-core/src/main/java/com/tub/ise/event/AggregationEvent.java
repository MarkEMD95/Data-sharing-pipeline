package com.tub.ise.event;

import java.util.Map;

public class AggregationEvent {

    private int eventVersion;
    private String eventId;
    private long timestamp;

    private Map<String, Object> config;
    private Map<String, Object> item;

    public AggregationEvent() {
    }

    public AggregationEvent(
            int eventVersion,
            String eventId,
            long timestamp,
            Map<String, Object> config,
            Map<String, Object> item) {

        this.eventVersion = eventVersion;
        this.eventId = eventId;
        this.timestamp = timestamp;
        this.config = config;
        this.item = item;
    }

    public int getEventVersion() {
        return eventVersion;
    }

    public String getEventId() {
        return eventId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public Map<String, Object> getConfig() {
        return config;
    }

    public Map<String, Object> getItem() {
        return item;
    }
}
