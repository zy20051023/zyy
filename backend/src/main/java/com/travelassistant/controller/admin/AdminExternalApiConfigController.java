package com.travelassistant.controller.admin;

import com.travelassistant.external.api.dto.ExternalApiConfigRequest;
import com.travelassistant.external.api.dto.ExternalApiConfigResponse;
import com.travelassistant.external.api.dto.ExternalApiConfigTestResponse;
import com.travelassistant.external.api.dto.ExternalApiEndpointRequest;
import com.travelassistant.external.api.dto.ExternalApiEndpointResponse;
import com.travelassistant.external.api.dto.ExternalApiEndpointTestRequest;
import com.travelassistant.external.api.dto.ExternalApiEndpointTestResponse;
import com.travelassistant.external.api.service.ExternalApiConfigService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/external-api-configs")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class AdminExternalApiConfigController {
    private final ExternalApiConfigService service;

    public AdminExternalApiConfigController(ExternalApiConfigService service) {
        this.service = service;
    }

    @GetMapping
    public List<ExternalApiConfigResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public ExternalApiConfigResponse detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExternalApiConfigResponse create(@RequestBody ExternalApiConfigRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ExternalApiConfigResponse update(@PathVariable Long id, @RequestBody ExternalApiConfigRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PatchMapping("/{id}/enable")
    public ExternalApiConfigResponse enable(@PathVariable Long id) {
        return service.enable(id);
    }

    @PostMapping("/{configId}/endpoints")
    @ResponseStatus(HttpStatus.CREATED)
    public ExternalApiEndpointResponse createEndpoint(@PathVariable Long configId,
                                                      @RequestBody ExternalApiEndpointRequest request) {
        return service.createEndpoint(configId, request);
    }

    @PutMapping("/{configId}/endpoints/{endpointId}")
    public ExternalApiEndpointResponse updateEndpoint(@PathVariable Long configId,
                                                      @PathVariable Long endpointId,
                                                      @RequestBody ExternalApiEndpointRequest request) {
        return service.updateEndpoint(configId, endpointId, request);
    }

    @DeleteMapping("/{configId}/endpoints/{endpointId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEndpoint(@PathVariable Long configId, @PathVariable Long endpointId) {
        service.deleteEndpoint(configId, endpointId);
    }

    @PostMapping("/{configId}/endpoints/{endpointId}/test")
    public ExternalApiEndpointTestResponse testEndpoint(@PathVariable Long configId,
                                                        @PathVariable Long endpointId,
                                                        @RequestBody(required = false) ExternalApiEndpointTestRequest request) {
        return service.testEndpoint(configId, endpointId, request);
    }

    @PostMapping("/{configId}/test")
    public ExternalApiConfigTestResponse testConfig(@PathVariable Long configId,
                                                    @RequestBody(required = false) ExternalApiEndpointTestRequest request) {
        return service.testConfig(configId, request);
    }
}
