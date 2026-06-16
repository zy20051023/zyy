package com.travelassistant.external.api.repository;

import com.travelassistant.external.api.model.ExternalApiEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExternalApiEndpointRepository extends JpaRepository<ExternalApiEndpoint, Long> {
    List<ExternalApiEndpoint> findByConfigIdOrderByIdAsc(Long configId);

    Optional<ExternalApiEndpoint> findFirstByConfigIdAndEndpointTypeAndEnabledTrueOrderByIdAsc(Long configId,
                                                                                               String endpointType);
}
