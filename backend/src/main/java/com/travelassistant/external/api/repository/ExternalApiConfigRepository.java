package com.travelassistant.external.api.repository;

import com.travelassistant.external.api.model.ExternalApiConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExternalApiConfigRepository extends JpaRepository<ExternalApiConfig, Long> {
    List<ExternalApiConfig> findByAbilityTypeOrderByPriorityAscIdAsc(String abilityType);

    List<ExternalApiConfig> findByAbilityTypeAndEnabledTrue(String abilityType);

    Optional<ExternalApiConfig> findFirstByAbilityTypeAndEnabledTrueOrderByPriorityAscIdAsc(String abilityType);
}
