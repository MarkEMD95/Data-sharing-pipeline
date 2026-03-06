package com.tub.ise.commondtos;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Shared utility for file-based pipeline processing.
 * Each service uses this to read input from a file path and write output to a new file.
 * Drop this class into any service's package.
 */
public class FileProcessingHelper {

    private final ObjectMapper objectMapper;
    private final String outputDir;

    public FileProcessingHelper(ObjectMapper objectMapper, String outputDir) {
        this.objectMapper = objectMapper;
        this.outputDir = outputDir;
    }

    /**
     * Read a JSON array from the given file path into a list of records.
     */
    public List<Map<String, Object>> readInputFile(String filePath) throws IOException {
        File file = new File(filePath);
        if (!file.exists() || !file.isFile()) {
            throw new IOException("Input file not found: " + filePath);
        }
        return objectMapper.readValue(file,
                new TypeReference<List<Map<String, Object>>>() {});
    }

    /**
     * Write processed data to a new timestamped output file.
     * Returns the absolute path of the written file.
     */
    public String writeOutputFile(String serviceName, Object data) throws IOException {
        Files.createDirectories(Paths.get(outputDir));
        String fileName = serviceName + "_" + Instant.now().toEpochMilli() + "_output.json";
        File outputFile = new File(outputDir, fileName);
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(outputFile, data);
        return outputFile.getAbsolutePath();
    }

    /**
     * Check whether a ServiceRequest is file-based (has filePath in metadata).
     */
    public static boolean isFileBased(ServiceRequest request) {
        return request.getMetadata() != null
                && request.getMetadata().containsKey("filePath")
                && request.getMetadata().get("filePath") != null
                && !request.getMetadata().get("filePath").isBlank();
    }

    /**
     * Extract the filePath from request metadata.
     */
    public static String getFilePath(ServiceRequest request) {
        return request.getMetadata().get("filePath");
    }
}
