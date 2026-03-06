package com.tub.ise.filterservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tub.ise.commondtos.FileProcessingHelper;
import com.tub.ise.commondtos.ServiceRequest;
import com.tub.ise.commondtos.ServiceResponse;
import com.tub.ise.filterservice.service.FilterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
public class FilterController {

    @Autowired
    private FilterService filterService;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${slow.controller.delay}")
    private long delay;

    @Value("${flaky.controller.rate}")
    private double errorRate;

    @PostMapping("/filter")
    public ServiceResponse filterData(@RequestBody ServiceRequest request) throws Exception {
        return process(request);
    }

    // 50% failure rate
    @PostMapping("/flaky-filter")
    public ServiceResponse flakyFilter(@RequestBody ServiceRequest request) throws Exception {
        if (Math.random() > errorRate) {
            throw new RuntimeException("Simulated failure");
        }
        return process(request);
    }

    // 2s delay
    @PostMapping("/slow-filter")
    public ServiceResponse slowFilter(@RequestBody ServiceRequest request) throws Exception {
        Thread.sleep(delay);
        return process(request);
    }

    private ServiceResponse process(ServiceRequest request) throws Exception {
        if (!FileProcessingHelper.isFileBased(request)) {
            return filterService.filter(request);
        }

        FileProcessingHelper fileHelper = new FileProcessingHelper(objectMapper, "/tmp/filter/output");
        String inputPath = FileProcessingHelper.getFilePath(request);
        List<Map<String, Object>> inputData = fileHelper.readInputFile(inputPath);

        ServiceResponse response = filterService.filter(new ServiceRequest(inputData, request.getConfig()));

        String outputPath = fileHelper.writeOutputFile("filter", response.getProcessedData());
        Map<String, String> metadata = new HashMap<>();
        metadata.put("filePath", outputPath);
        response.setMetadata(metadata);
        return response;
    }
}