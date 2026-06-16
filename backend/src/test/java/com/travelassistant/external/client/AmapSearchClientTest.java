package com.travelassistant.external.client;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.config.ExternalInfoProperties;
import com.travelassistant.external.dto.SearchInfoDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AmapSearchClientTest {
    @Test
    void getSearchInfoFormatsPoiAddressAndBusinessAreaForFirstTwoSpots() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setSearchApiKey("test-key");
        properties.setSearchEndpoint("https://amap.test/v3/place/text");
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AmapSearchClient client = new AmapSearchClient(properties, restTemplate);

        server.expect(requestTo(startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "test-key"))
                .andExpect(queryParam("keywords", "%E5%AE%BD%E7%AA%84%E5%B7%B7%E5%AD%90"))
                .andExpect(queryParam("city", "%E6%88%90%E9%83%BD"))
                .andExpect(queryParam("extensions", "all"))
                .andRespond(withSuccess(pois("宽窄巷子", "四川省成都市青羊区长顺街", "宽窄巷子"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(startsWith("https://amap.test/v3/place/text")))
                .andExpect(queryParam("key", "test-key"))
                .andExpect(queryParam("keywords", "%E6%AD%A6%E4%BE%AF%E7%A5%A0"))
                .andExpect(queryParam("city", "%E6%88%90%E9%83%BD"))
                .andExpect(queryParam("extensions", "all"))
                .andRespond(withSuccess(pois("武侯祠", "四川省成都市武侯区武侯祠大街", "武侯祠"), MediaType.APPLICATION_JSON));

        SearchInfoDto info = client.getSearchInfo(request(), List.of(spot("宽窄巷子"), spot("武侯祠"), spot("春熙路")));

        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("宽窄巷子")));
        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("青羊区长顺街")));
        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("武侯祠大街")));
        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("开放时间")));
        assertFalse(info.isFallback());
        server.verify();
    }

    @Test
    void getSearchInfoAddsVerificationNoticeWhenPoiResultIsEmpty() {
        ExternalInfoProperties properties = new ExternalInfoProperties();
        properties.setSearchApiKey("test-key");
        properties.setSearchEndpoint("https://amap.test/v3/place/text");
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        AmapSearchClient client = new AmapSearchClient(properties, restTemplate);

        server.expect(requestTo(startsWith("https://amap.test/v3/place/text")))
                .andRespond(withSuccess("{\"status\":\"1\",\"pois\":[]}", MediaType.APPLICATION_JSON));

        SearchInfoDto info = client.getSearchInfo(request(), List.of(spot("冷门景点")));

        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("未检索到")));
        assertTrue(info.getNotices().stream().anyMatch(notice -> notice.contains("冷门景点")));
        assertFalse(info.isFallback());
        server.verify();
    }

    private TravelRequestDto request() {
        TravelRequestDto request = new TravelRequestDto();
        request.setDestinationCity("成都");
        return request;
    }

    private TravelPlanDto.ScenicRecommendation spot(String name) {
        TravelPlanDto.ScenicRecommendation spot = new TravelPlanDto.ScenicRecommendation();
        spot.setName(name);
        return spot;
    }

    private String pois(String name, String address, String businessArea) {
        return "{"
                + "\"status\":\"1\","
                + "\"pois\":[{\"name\":\"" + name + "\",\"address\":\"" + address + "\",\"business_area\":\"" + businessArea + "\"}]"
                + "}";
    }
}
