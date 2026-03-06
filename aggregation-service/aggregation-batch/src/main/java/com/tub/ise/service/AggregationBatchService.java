package com.tub.ise.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tub.ise.commondtos.BatchRequest;
import com.tub.ise.commondtos.BatchResponse;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AggregationBatchService {

    private final ObjectMapper objectMapper;

    // Directory where output result files are written
    private static final String OUTPUT_DIR = "/tmp/aggregation-batch/output";

    public AggregationBatchService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public BatchResponse process(BatchRequest request) {
        String inputPath = request.getFilePath();

        // --- 1. Validate input file ---
        File inputFile = new File(inputPath);
        if (!inputFile.exists() || !inputFile.isFile()) {
            return new BatchResponse(inputPath,
                    "Input file not found: " + inputPath);
        }

        // --- 2. Read JSON file into list of records ---
        List<Map<String, Object>> data;
        try {
            data = objectMapper.readValue(inputFile,
                    new TypeReference<List<Map<String, Object>>>() {});
        } catch (IOException e) {
            return new BatchResponse(inputPath,
                    "Failed to parse input file: " + e.getMessage());
        }

        if (data == null || data.isEmpty()) {
            return new BatchResponse(inputPath,
                    "Input file is empty or contains no records");
        }

        // --- 3. Extract aggregation config ---
        Map<String, Object> config = request.getConfig();
        String groupBy  = (String) config.get("group_by");
        String operation = (String) config.get("operation");
        String field     = (String) config.get("field");

        if (groupBy == null || operation == null || field == null) {
            return new BatchResponse(inputPath,
                    "Config must include 'group_by', 'operation', and 'field'");
        }

        // --- 4. Run aggregation (mirrors existing AggregationService logic) ---
        List<Map<String, Object>> results;
        try {
            results = aggregate(data, groupBy, operation, field);
        } catch (IllegalArgumentException e) {
            return new BatchResponse(inputPath, "Aggregation error: " + e.getMessage());
        }

        // --- 5. Write results to output file ---
        String outputPath;
        try {
            outputPath = writeOutputFile(inputFile.getName(), results);
        } catch (IOException e) {
            return new BatchResponse(inputPath,
                    "Failed to write output file: " + e.getMessage());
        }

        return new BatchResponse(inputPath, outputPath, results, data.size());
    }

    // -------------------------------------------------------------------------
    // Core aggregation logic — mirrors AggregationService from aggregation-core
    // -------------------------------------------------------------------------
    private List<Map<String, Object>> aggregate(List<Map<String, Object>> data,
                                                 String groupBy,
                                                 String operation,
                                                 String field) {
        String resultKey = operation + "_" + field;

        return data.stream()
                .collect(Collectors.groupingBy(item -> item.get(groupBy)))
                .entrySet().stream()
                .map(entry -> Map.of(
                        groupBy,   entry.getKey(),
                        resultKey, calculate(entry.getValue(), operation, field)
                ))
                .collect(Collectors.toList());
    }

    private Object calculate(List<Map<String, Object>> group, String operation, String field) {
        switch (operation.toLowerCase()) {
            case "sum":
                return group.stream()
                        .mapToDouble(item -> ((Number) item.get(field)).doubleValue())
                        .sum();
            case "average":
                return group.stream()
                        .mapToDouble(item -> ((Number) item.get(field)).doubleValue())
                        .average()
                        .orElse(0.0);
            case "count":
                return group.size();
            case "max":
                return group.stream()
                        .mapToDouble(item -> ((Number) item.get(field)).doubleValue())
                        .max()
                        .orElse(0.0);
            case "min":
                return group.stream()
                        .mapToDouble(item -> ((Number) item.get(field)).doubleValue())
                        .min()
                        .orElse(0.0);
            default:
                throw new IllegalArgumentException("Unsupported operation: " + operation);
        }
    }

    // -------------------------------------------------------------------------
    // Write aggregated results to a timestamped JSON file in OUTPUT_DIR
    // -------------------------------------------------------------------------
    private String writeOutputFile(String inputFileName, List<Map<String, Object>> results)
            throws IOException {

        Path outputDir = Paths.get(OUTPUT_DIR);
        Files.createDirectories(outputDir);

        // e.g. result_mydata.json_1712345678.json
        String outputFileName = "result_" + inputFileName + "_" + Instant.now().toEpochMilli() + ".json";
        Path outputPath = outputDir.resolve(outputFileName);

        objectMapper.writerWithDefaultPrettyPrinter().writeValue(outputPath.toFile(), results);

        return outputPath.toString();
    }
}
