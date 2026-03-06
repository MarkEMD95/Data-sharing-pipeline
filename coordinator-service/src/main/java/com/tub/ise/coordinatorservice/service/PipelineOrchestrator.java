package com.tub.ise.coordinatorservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tub.ise.commondtos.FileProcessingHelper;
import com.tub.ise.commondtos.ServiceRequest;
import com.tub.ise.commondtos.ServiceResponse;
import com.tub.ise.coordinatorservice.config.PipelineConfig;
import com.tub.ise.coordinatorservice.config.PipelineStepConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PipelineOrchestrator {

    private final ServiceClientFactory clientFactory;
    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final NonexistentServiceClient nonexistentServiceClient;
    private final AggregationIngestClient aggregationIngestClient;
    private final FileProcessingHelper fileHelper;

    @Autowired
    private RestTemplate restTemplate;

    public PipelineOrchestrator(ServiceClientFactory clientFactory,
                                ResourceLoader resourceLoader,
                                ObjectMapper objectMapper,
                                NonexistentServiceClient nonexistentServiceClient,
                                AggregationIngestClient aggregationIngestClient) {
        this.clientFactory = clientFactory;
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.nonexistentServiceClient = nonexistentServiceClient;
        this.aggregationIngestClient = aggregationIngestClient;
        this.fileHelper = new FileProcessingHelper(objectMapper, "output");
    }

    public void executePipelineInputFile(PipelineConfig pipelineConfig) {
        try {
            Resource inputResource = resourceLoader.getResource(pipelineConfig.getInputFile());
            List<Map<String, Object>> inputData = objectMapper.readValue(
                    inputResource.getInputStream(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class));

            // Write initial data to disk — first step receives a filePath
            String currentFilePath = fileHelper.writeOutputFile(
                    "input_" + pipelineConfig.getName(), inputData);

            currentFilePath = executeSteps(pipelineConfig, currentFilePath);

            System.out.println("Pipeline complete: " + pipelineConfig.getName()
                    + " | final output: " + currentFilePath);

        } catch (IOException e) {
            throw new RuntimeException("Pipeline execution failed", e);
        }
    }

    public void executePipelineInputUrl(PipelineConfig pipelineConfig) {
        try {
            Thread.sleep(3000);
            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0");
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<String> jsonData = restTemplate.exchange(
                    pipelineConfig.getInputFile(), HttpMethod.GET, entity, String.class);

            Map<String, Object> jsonMap = objectMapper.readValue(jsonData.getBody(), Map.class);
            Object indexObj = jsonMap.get("index");
            if (!(indexObj instanceof List)) throw new RuntimeException("Expected 'index' to be a list");

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> inputData = (List<Map<String, Object>>) indexObj;

            // Write fetched data to disk — first step receives a filePath
            String currentFilePath = fileHelper.writeOutputFile(
                    "input_" + pipelineConfig.getName(), inputData);

            currentFilePath = executeSteps(pipelineConfig, currentFilePath);

            System.out.println("Pipeline complete: " + pipelineConfig.getName()
                    + " | final output: " + currentFilePath);

        } catch (IOException e) {
            throw new RuntimeException("Pipeline execution failed", e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    // -------------------------------------------------------------------------
    // Execute all steps in declared order, threading filePath through each one.
    //
    // Each step receives:
    //   - request.data        = current in-memory data (for backward compat)
    //   - request.metadata    = { filePath: <path to current output file> }
    //   - request.config      = step-specific config
    //
    // Each step returns a ServiceResponse with metadata.filePath pointing to
    // the file it wrote. The orchestrator threads this into the next step.
    //
    // Special case: "aggregation" step triggers aggregation-ingest which fans
    // out to both stream (Kafka) and batch (file) pipelines in parallel.
    // -------------------------------------------------------------------------
    private String executeSteps(PipelineConfig pipelineConfig, String initialFilePath) throws IOException {
        String currentFilePath = initialFilePath;
        String processingMode = pipelineConfig.getProcessingMode();

        for (PipelineStepConfig step : pipelineConfig.getSteps()) {
            System.out.println("Executing step: " + step.getService()
                    + " | input: " + currentFilePath);

            if ("aggregation".equalsIgnoreCase(step.getService())) {
                // Fan-out: stream + batch triggered via aggregation-ingest
                currentFilePath = triggerIngest(currentFilePath, step.getConfig(), processingMode);

            } else {
                // Standard step: filter, anonymization, formatting, or any future service
                List<Map<String, Object>> currentData = fileHelper.readInputFile(currentFilePath);

                Map<String, String> metadata = new HashMap<>();
                metadata.put("filePath", currentFilePath);

                ServiceRequest request = new ServiceRequest(currentData, step.getConfig(), metadata);
                ServiceResponse response = processStepWithMode(step, request, processingMode);

                // Use the filePath the service wrote, or save the response ourselves
                String nextFilePath = response.getMetadataValue("filePath");
                if (nextFilePath != null && !nextFilePath.isBlank()) {
                    currentFilePath = nextFilePath;
                } else {
                    Object outputData = response.getProcessedDataString() != null
                            ? response.getProcessedDataString()
                            : response.getProcessedData();
                    currentFilePath = fileHelper.writeOutputFile(step.getService(), outputData);
                }
            }

            System.out.println("Step complete: " + step.getService()
                    + " | output: " + currentFilePath);
        }

        return currentFilePath;
    }

    // -------------------------------------------------------------------------
    // Trigger aggregation-ingest with current filePath in metadata.
    // Ingest fans out to stream (Kafka) and batch (file) in parallel.
    // Returns currentFilePath unchanged — batch service produces its own output.
    // -------------------------------------------------------------------------
    private String triggerIngest(String filePath,
                                 Map<String, Object> aggregationConfig,
                                 String processingMode) throws IOException {
        List<Map<String, Object>> currentData = fileHelper.readInputFile(filePath);

        Map<String, String> metadata = new HashMap<>();
        metadata.put("filePath", filePath);

        ServiceRequest ingestRequest = new ServiceRequest(currentData, aggregationConfig, metadata);

        try {
            switch (processingMode != null ? processingMode : "NORMAL") {
                case "FLAKY"      -> aggregationIngestClient.ingestFlaky(ingestRequest);
                case "SLOW"       -> aggregationIngestClient.ingestSlow(ingestRequest);
                case "BROKEN_URL" -> { return filePath; }
                default           -> aggregationIngestClient.ingest(ingestRequest);
            }
        } catch (Exception e) {
            System.err.println("Ingest trigger failed: " + e.getMessage());
        }

        return filePath;
    }

    // -------------------------------------------------------------------------
    // Step routing
    // -------------------------------------------------------------------------
    private ServiceResponse processStepWithMode(PipelineStepConfig step,
                                                ServiceRequest request,
                                                String processingMode) {
        return switch (processingMode != null ? processingMode : "NORMAL") {
            case "FLAKY"      -> clientFactory.getClient(step.getService()).processFlaky(request);
            case "SLOW"       -> clientFactory.getClient(step.getService()).processSlow(request);
            case "BROKEN_URL" -> nonexistentServiceClient.process(request);
            default           -> clientFactory.getClient(step.getService()).processNormal(request);
        };
    }
}
