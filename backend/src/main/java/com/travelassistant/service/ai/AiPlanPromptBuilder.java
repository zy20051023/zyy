package com.travelassistant.service.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.scenicprice.service.ScenicTicketPriceViewMapper;
import com.travelassistant.scenicprice.service.ScenicTicketPriceViewMapper.ScenicTicketPriceView;
import com.travelassistant.service.DestinationResourceService.DestinationResources;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class AiPlanPromptBuilder {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ScenicTicketPriceViewMapper ticketPriceViewMapper;

    public AiPlanPromptBuilder(ScenicTicketPriceViewMapper ticketPriceViewMapper) {
        this.ticketPriceViewMapper = ticketPriceViewMapper;
    }

    public String build(TravelRequestDto request, DestinationResources resources) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("request", requestPayload(request));
        payload.put("resourcePolicy", "只能从 candidateResources 中选择景点、酒店、美食；不得编造不存在的 POI 名称。");
        payload.put("candidateResources", candidatePayload(resources));

        return "你是一个 AI 旅游规划师，需要读懂用户任意补充需求，并把真实候选 POI 整合成可执行行程。\n"
                + "请严格遵守：\n"
                + "1. selectedScenicSpotNames、selectedHotelNames、selectedFoodNames 只能使用候选资源里的 name。\n"
                + "2. 如果候选资源不足，要在 tips 中说明不足，不要编造景点、酒店或餐厅。\n"
                + "3. 特殊需求 specialNeeds 是自然语言，请理解真实意图，不要只做关键词匹配。\n"
                + "4. 如果 specialNeeds 点名具体景点，且 candidateResources.scenicSpots 中有同名或高度相关候选，必须优先纳入 selectedScenicSpotNames 和 dayPlans；如果没有候选，要在 tips 说明没有查到真实候选。\n"
                + "5. 每天 dayPlans 必须包含 day、theme、routeSummary、schedule；schedule 含 time、title、description、transport、costHint。\n"
                + "6. budgetItems 必须使用真实门票、酒店、餐饮候选价格估算；未知价格请说明为待确认，不要全部写 0 元。\n"
                + "7. 如果用户表达想花钱、付费体验、不要全免费，优先选择 ticketPriceKnown=true 且 ticketPrice>0 的景点；不足时选择 ticketPriceLabel=门票待确认 的景区，并在预算中预留门票费用。\n"
                + "8. 多天行程的餐饮要轮换安排；候选美食足够时 selectedFoodNames 至少覆盖每天一种，不要每天推荐同一种吃法。\n"
                + "9. 只返回 JSON，不要 Markdown，不要解释。\n"
                + "返回 JSON 字段：title, overview, understoodNeeds, planningStrategy, selectedScenicSpotNames, "
                + "selectedHotelNames, selectedFoodNames, dayPlans, budgetItems, tips。\n"
                + "输入数据：\n"
                + toJson(payload);
    }

    private Map<String, Object> requestPayload(TravelRequestDto request) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("destinationCity", request.getDestinationCity());
        data.put("days", request.getDays());
        data.put("peopleCount", request.getPeopleCount());
        data.put("peopleType", request.getPeopleType());
        data.put("budget", request.getBudget());
        data.put("arrivalTransport", request.getArrivalTransport());
        data.put("cityTransport", request.getCityTransport());
        data.put("travelStyle", request.getTravelStyle());
        data.put("scenicPreferences", request.getScenicPreferences());
        data.put("foodPreference", request.getFoodPreference());
        data.put("hotelPreference", request.getHotelPreference());
        data.put("specialNeeds", request.getSpecialNeeds());
        data.put("startDate", request.getStartDate());
        return data;
    }

    private Map<String, Object> candidatePayload(DestinationResources resources) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("city", resources.getCity());
        data.put("usedExternalSearch", resources.isUsedExternalSearch());
        data.put("externalSearchAvailable", resources.isExternalSearchAvailable());
        data.put("scenicSpots", resources.getScenicSpots().stream()
                .map(this::scenicPayload)
                .collect(Collectors.toList()));
        data.put("hotels", resources.getHotels().stream()
                .map(this::hotelPayload)
                .collect(Collectors.toList()));
        data.put("foods", resources.getFoods().stream()
                .map(this::foodPayload)
                .collect(Collectors.toList()));
        return data;
    }

    private Map<String, Object> scenicPayload(ScenicSpot spot) {
        ScenicTicketPriceView ticketView = ticketPriceViewMapper.toView(spot);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", spot.getName());
        data.put("type", spot.getType());
        data.put("tags", spot.getTags());
        data.put("address", spot.getAddress());
        data.put("location", spot.getLocation());
        data.put("ticketPrice", ticketView.getTicketPrice());
        data.put("ticketPriceLabel", ticketView.getTicketPriceLabel());
        data.put("ticketPriceKnown", ticketView.isTicketPriceKnown());
        data.put("rating", spot.getRating());
        data.put("heat", spot.getHeat());
        data.put("suggestedHours", spot.getSuggestedHours());
        data.put("reason", spot.getReason());
        return data;
    }

    private Map<String, Object> hotelPayload(Hotel hotel) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", hotel.getName());
        data.put("area", hotel.getArea());
        data.put("level", hotel.getLevel());
        data.put("pricePerNight", hotel.getPricePerNight());
        data.put("rating", hotel.getRating());
        data.put("reason", hotel.getReason());
        return data;
    }

    private Map<String, Object> foodPayload(Food food) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", food.getName());
        data.put("area", food.getArea());
        data.put("taste", food.getTaste());
        data.put("averagePrice", food.getAveragePrice());
        data.put("reason", food.getReason());
        return data;
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            throw new AiTravelPlanningException("AI 规划提示词构造失败", ex);
        }
    }
}
