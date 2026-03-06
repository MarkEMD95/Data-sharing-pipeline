package com.tub.ise.commondtos;

import java.util.List;
import java.util.Map;

public class BatchResponse {

    private String inputFilePath;              // path of the file that was processed
    private String outputFilePath;             // path where aggregated results were written
    private List<Map<String, Object>> results; // the aggregated result rows
    private int inputRecordCount;              // how many raw records were read
    private int outputRecordCount;             // how many aggregated groups were produced
    private String status;                     // SUCCESS or ERROR
    private String errorMessage;               // populated only on ERROR

    public BatchResponse() {}

    // Success constructor
    public BatchResponse(String inputFilePath,
                         String outputFilePath,
                         List<Map<String, Object>> results,
                         int inputRecordCount) {
        this.inputFilePath = inputFilePath;
        this.outputFilePath = outputFilePath;
        this.results = results;
        this.inputRecordCount = inputRecordCount;
        this.outputRecordCount = results != null ? results.size() : 0;
        this.status = "SUCCESS";
    }

    // Error constructor
    public BatchResponse(String inputFilePath, String errorMessage) {
        this.inputFilePath = inputFilePath;
        this.status = "ERROR";
        this.errorMessage = errorMessage;
    }

    public String getInputFilePath() { return inputFilePath; }
    public void setInputFilePath(String inputFilePath) { this.inputFilePath = inputFilePath; }

    public String getOutputFilePath() { return outputFilePath; }
    public void setOutputFilePath(String outputFilePath) { this.outputFilePath = outputFilePath; }

    public List<Map<String, Object>> getResults() { return results; }
    public void setResults(List<Map<String, Object>> results) { this.results = results; }

    public int getInputRecordCount() { return inputRecordCount; }
    public void setInputRecordCount(int inputRecordCount) { this.inputRecordCount = inputRecordCount; }

    public int getOutputRecordCount() { return outputRecordCount; }
    public void setOutputRecordCount(int outputRecordCount) { this.outputRecordCount = outputRecordCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}