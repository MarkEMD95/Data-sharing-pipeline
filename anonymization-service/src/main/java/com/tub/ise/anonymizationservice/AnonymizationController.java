package com.tub.ise.anonymizationservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tub.ise.anonymizationservice.service.AnonymizationService;
import com.tub.ise.commondtos.FileProcessingHelper;
import com.tub.ise.commondtos.ServiceRequest;
import com.tub.ise.commondtos.ServiceResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
public class AnonymizationController {

    @Autowired
    private AnonymizationService anonymizationService;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${slow.controller.delay}")
    private long delay;

    @Value("${flaky.controller.rate}")
    private double errorRate;

    @PostMapping("/anonymize")
    public ServiceResponse anonymize(@RequestBody ServiceRequest request) throws Exception {
        return process(request);
    }


    // 50% failure rate
    @PostMapping("/flaky-anonymize")
    public ServiceResponse flakyAnonymize(@RequestBody ServiceRequest request) throws Exception {
        if (Math.random() > errorRate) {
            throw new RuntimeException("Simulated failure");
        }
        return process(request);
    }

    // 2s delay
    @PostMapping("/slow-anonymize")
    public ServiceResponse slowAnonymize(@RequestBody ServiceRequest request) throws Exception {
        Thread.sleep(delay);
        return process(request);
    }

    @PostMapping("/block-anonymize")
    public ServiceResponse blockAnonymize(@RequestBody ServiceRequest request) throws Exception {
        return process(request);
    }

    private ServiceResponse process(ServiceRequest request) throws Exception {
        if (!FileProcessingHelper.isFileBased(request)) {
            List<Map<String, Object>> result = anonymizationService.anonymize(
                    request.getData(), request.getConfig());
            return new ServiceResponse(result);
        }

        FileProcessingHelper fileHelper = new FileProcessingHelper(objectMapper, "/tmp/anonymization/output");
        String inputPath = FileProcessingHelper.getFilePath(request);
        List<Map<String, Object>> inputData = fileHelper.readInputFile(inputPath);

        List<Map<String, Object>> result = anonymizationService.anonymize(inputData, request.getConfig());

        String outputPath = fileHelper.writeOutputFile("anonymization", result);
        Map<String, String> metadata = new HashMap<>();
        metadata.put("filePath", outputPath);
        ServiceResponse response = new ServiceResponse(result);
        response.setMetadata(metadata);
        return response;
    }
}