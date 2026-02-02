package com.tub.ise.coordinatorservice.service;


import com.tub.ise.commondtos.ServiceRequest;
import com.tub.ise.commondtos.ServiceResponse;
import org.springframework.stereotype.Service;

@Service
public class AggregationServiceClient implements ServiceClient {

    private final AggregationIngestClient ingestClient;
    private final AggregationServingClient servingClient;

    public AggregationServiceClient(
            AggregationIngestClient ingestClient,
            AggregationServingClient servingClient) {
        this.ingestClient = ingestClient;
        this.servingClient = servingClient;
    }

    @Override
    public ServiceResponse processNormal(ServiceRequest request) {
        ingestClient.ingest(request);
        return servingClient.aggregate(request);
    }

    @Override
    public ServiceResponse processFlaky(ServiceRequest request) {
        ingestClient.ingestFlaky(request);
        return servingClient.aggregate(request);
    }

    @Override
    public ServiceResponse processSlow(ServiceRequest request) {
        ingestClient.ingestSlow(request);
        return servingClient.aggregate(request);
    }

    @Override
    public ServiceResponse processBlock(ServiceRequest request) {
        ingestClient.ingestBlock(request);
        return servingClient.aggregate(request);
    }
}
