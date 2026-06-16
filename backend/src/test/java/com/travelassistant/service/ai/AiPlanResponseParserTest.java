package com.travelassistant.service.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiPlanResponseParserTest {
    private final AiPlanResponseParser parser = new AiPlanResponseParser();

    @Test
    void parsesPlainJsonResponse() {
        AiPlanResponse response = parser.parse(validJson());

        assertEquals("少走路、午休", response.getUnderstoodNeeds().get(0));
        assertEquals("慢节奏亲子路线", response.getPlanningStrategy());
        assertEquals("少林寺", response.getSelectedScenicSpotNames().get(0));
    }

    @Test
    void parsesJsonWrappedInMarkdownFence() {
        AiPlanResponse response = parser.parse("```json\n" + validJson() + "\n```");

        assertEquals("郑州2日AI旅行计划", response.getTitle());
    }

    @Test
    void parsesJsonEmbeddedInModelExplanation() {
        AiPlanResponse response = parser.parse("已为你生成行程：\n" + validJson() + "\n请参考。");

        assertEquals("郑州2日AI旅行计划", response.getTitle());
    }

    @Test
    void acceptsSingleStringForListFields() {
        AiPlanResponse response = parser.parse(validJson().replace("\"understoodNeeds\":[\"少走路、午休\"]",
                "\"understoodNeeds\":\"少走路、午休\""));

        assertEquals("少走路、午休", response.getUnderstoodNeeds().get(0));
    }

    @Test
    void rejectsInvalidJson() {
        assertThrows(AiTravelPlanningException.class, () -> parser.parse("不是 JSON"));
    }

    private String validJson() {
        return "{"
                + "\"title\":\"郑州2日AI旅行计划\","
                + "\"overview\":\"围绕真实候选地点安排慢节奏行程。\","
                + "\"understoodNeeds\":[\"少走路、午休\"],"
                + "\"planningStrategy\":\"慢节奏亲子路线\","
                + "\"selectedScenicSpotNames\":[\"少林寺\"],"
                + "\"selectedHotelNames\":[\"郑州舒适酒店\"],"
                + "\"selectedFoodNames\":[\"胡辣汤\"],"
                + "\"dayPlans\":[{\"day\":1,\"theme\":\"抵达适应\",\"routeSummary\":\"酒店到少林寺\",\"schedule\":[{\"time\":\"09:00\",\"title\":\"出发\",\"description\":\"打车前往\",\"transport\":\"打车\",\"costHint\":\"按实际费用\"}]}],"
                + "\"budgetItems\":[{\"name\":\"门票体验\",\"amount\":240,\"description\":\"少林寺门票\"}],"
                + "\"tips\":[\"提前预约\"]"
                + "}";
    }
}
