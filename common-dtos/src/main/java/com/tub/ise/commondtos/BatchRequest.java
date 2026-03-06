package com.tub.ise.commondtos;

import java.util.Map;

public class BatchRequest {

    private String filePath;              // absolute path to the input JSON file on disk
    private Map<String, Object> config;   // aggregation config: group_by, operation, field
    private Map<String, String> metadata; // optional pipeline tracking metadata

    public BatchRequest() {}

    public BatchRequest(String filePath, Map<String, Object> config) {
        this.filePath = filePath;
        this.config = config;
    }

    public BatchRequest(String filePath, Map<String, Object> config, Map<String, String> metadata) {
        this.filePath = filePath;
        this.config = config;
        this.metadata = metadata;
    }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public Map<String, Object> getConfig() { return config; }
    public void setConfig(Map<String, Object> config) { this.config = config; }

    public Map<String, String> getMetadata() { return metadata; }
    public void setMetadata(Map<String, String> metadata) { this.metadata = metadata; }
}