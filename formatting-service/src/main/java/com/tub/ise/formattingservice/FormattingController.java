package com.tub.ise.formattingservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tub.ise.commondtos.FileProcessingHelper;
import com.tub.ise.commondtos.ServiceRequest;
import com.tub.ise.commondtos.ServiceResponse;
import com.tub.ise.formattingservice.service.FormattingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
public class FormattingController {

    @Autowired
    private FormattingService formattingService;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${slow.controller.delay}")
    private long delay;

    @Value("${flaky.controller.rate}")
    private double errorRate;

    @PostMapping("/format")
    public ServiceResponse formatData(@RequestBody ServiceRequest request) throws Exception {
        return process(request);
    }


    // 50% failure rate
    @PostMapping("/flaky-format")
    public ServiceResponse flakyFormat(@RequestBody ServiceRequest request) throws Exception {
        if (Math.random() > errorRate) {
            throw new RuntimeException("Simulated failure");
        }
        return process(request);
    }

    // 2s delay
    @PostMapping("/slow-format")
    public ServiceResponse slowFormat(@RequestBody ServiceRequest request) throws Exception {
        Thread.sleep(delay);
        return process(request);
    }

    private ServiceResponse process(ServiceRequest request) throws Exception {
        if (!FileProcessingHelper.isFileBased(request)) {
            return formattingService.castAndFormat(request);
        }

        FileProcessingHelper fileHelper = new FileProcessingHelper(objectMapper, "/tmp/formatting/output");
        String inputPath = FileProcessingHelper.getFilePath(request);
        List<Map<String, Object>> inputData = fileHelper.readInputFile(inputPath);

        ServiceResponse inMemoryResponse = formattingService.castAndFormat(
                new ServiceRequest(inputData, request.getConfig()));

        Object outputData = inMemoryResponse.getProcessedDataString() != null
                ? inMemoryResponse.getProcessedDataString()
                : inMemoryResponse.getProcessedData();
        String outputPath = fileHelper.writeOutputFile("formatting", outputData);

        Map<String, String> metadata = new HashMap<>();
        metadata.put("filePath", outputPath);
        inMemoryResponse.setMetadata(metadata);
        return inMemoryResponse;
    }
}