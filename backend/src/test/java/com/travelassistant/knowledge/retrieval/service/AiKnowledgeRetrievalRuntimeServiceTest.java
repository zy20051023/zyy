package com.travelassistant.knowledge.retrieval.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.knowledge.retrieval.model.AiRetrievalConfig;
import com.travelassistant.knowledge.retrieval.repository.AiRetrievalConfigRepository;
import com.travelassistant.security.SecretCryptoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
class AiKnowledgeRetrievalRuntimeServiceTest {
    private final SecretCryptoService cryptoService = new SecretCryptoService();

    @Autowired
    private AiRetrievalConfigRepository repository;

    @BeforeEach
    void cleanConfigs() {
        repository.deleteAll();
    }

    @Test
    void defaultsLocalKnowledgeToEnabledWhenNoAdminConfigExists() {
        AiKnowledgeRetrievalRuntimeService service = new AiKnowledgeRetrievalRuntimeService(repository, new RestTemplate(), cryptoService);

        assertTrue(service.isLocalKnowledgeEnabled());
    }

    @Test
    void invokesEnabledThirdPartySearchConfigAndMapsFirstResult() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AiKnowledgeRetrievalRuntimeService service = new AiKnowledgeRetrievalRuntimeService(repository, restTemplate, cryptoService);
        createThirdPartySearchConfig();

        server.expect(requestTo(startsWith("https://search.example.test/query")))
                .andExpect(request -> assertTrue(request.getURI().getRawQuery().contains("q=%E6%88%90%E9%83%BD%20%E4%BA%B2%E5%AD%90%20%E5%8D%9A%E7%89%A9%E9%A6%86")))
                .andExpect(request -> assertTrue(request.getURI().getRawQuery().contains("city=%E6%88%90%E9%83%BD")))
                .andExpect(header("Authorization", "Bearer retrieval-runtime-key"))
                .andRespond(withSuccess("{\"data\":{\"items\":[{\"title\":\"成都最新预约提醒\",\"snippet\":\"热门博物馆需要提前预约。\"}]}}",
                        MediaType.APPLICATION_JSON));

        List<AiKnowledgeRetrievalResult> results = service.search(request(), plan());

        assertEquals(1, results.size());
        assertEquals("成都最新预约提醒", results.get(0).getTitle());
        assertEquals("热门博物馆需要提前预约。", results.get(0).getContent());
        assertEquals("custom-search", results.get(0).getProvider());
        server.verify();
    }

    private void createThirdPartySearchConfig() {
        AiRetrievalConfig config = new AiRetrievalConfig();
        config.setRetrievalType("web-search");
        config.setProvider("custom-search");
        config.setDisplayName("自定义搜索");
        config.setEndpointUrl("https://search.example.test/query");
        config.setAuthType("header-bearer");
        config.setApiKey(cryptoService.encrypt("retrieval-runtime-key"));
        config.setKeyParamName("Authorization");
        config.setRequestTemplate("{\"query\":{\"q\":\"{{query}}\",\"city\":\"{{city}}\"}}");
        config.setResponseMapping("{\"itemsPath\":\"data.items\",\"titlePath\":\"title\",\"contentPath\":\"snippet\"}");
        config.setEnabled(true);
        config.setPriority(1);
        repository.save(config);
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        request.setDays(2);
        request.setPeopleCount(3);
        request.setPeopleType("家庭");
        request.setBudget(BigDecimal.valueOf(3600));
        request.setArrivalTransport("高铁");
        request.setCityTransport("地铁公交");
        request.setTravelStyle("慢节奏");
        request.setScenicPreferences(List.of("亲子", "博物馆"));
        request.setFoodPreference("本地特色");
        request.setHotelPreference("舒适型");
        request.setSpecialNeeds("雨天备选");
        return request;
    }

    private TravelPlanDto plan() {
        TravelPlanDto plan = new TravelPlanDto();
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName("成都博物馆");
        spot.setReason("亲子博物馆");
        plan.setScenicSpots(List.of(spot));
        return plan;
    }
}
