package com.travelassistant.service;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;

class TravelPlanKnowledgeEnhancementTest {
    @Test
    void travelPlanServiceConstructorNoLongerRequiresKnowledgeDependencies() {
        Constructor<?> constructor = TravelPlanService.class.getConstructors()[0];
        List<String> parameterTypeNames = Arrays.stream(constructor.getParameterTypes())
                .map(Class::getName)
                .collect(Collectors.toList());

        assertFalse(parameterTypeNames.stream().anyMatch(name -> name.contains("KnowledgeRetrievalService")));
        assertFalse(parameterTypeNames.stream().anyMatch(name -> name.contains("AiKnowledgeRetrievalRuntimeService")));
    }
}
