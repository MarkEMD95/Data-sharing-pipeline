package com.tub.ise;

import com.tub.ise.commondtos.ServiceRequest;
import com.tub.ise.commondtos.ServiceResponse;
import com.tub.ise.service.ServingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;

@RestController
public class AggregationServingController {

    private final ServingService servingService;

    @Value("${serving.mode:SYNC_PUBLISH}")
    private String servingMode;

    public AggregationServingController(ServingService servingService) {
        this.servingService = servingService;
    }

    @PostMapping("/aggregate")
    public ServiceResponse aggregate(@RequestBody ServiceRequest request) {
        List<Map<String, Object>> merged = servingService.aggregateFromViews(request.getConfig());
        return new ServiceResponse(merged);
    }

}
