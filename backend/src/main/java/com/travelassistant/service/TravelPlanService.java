package com.travelassistant.service;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.external.dto.ExternalInfoDto;
import com.travelassistant.external.service.ExternalInfoService;
import com.travelassistant.repository.ScenicSpotRepository;
import com.travelassistant.service.DestinationResourceService.DestinationResources;
import com.travelassistant.service.ai.AiTravelPlannerService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TravelPlanService {
    private final ScenicSpotRepository scenicSpotRepository;
    private final ExternalInfoService externalInfoService;
    private final DestinationResourceService destinationResourceService;
    private final AiTravelPlannerService aiTravelPlannerService;

    public TravelPlanService(ScenicSpotRepository scenicSpotRepository,
                             ExternalInfoService externalInfoService,
                             DestinationResourceService destinationResourceService,
                             AiTravelPlannerService aiTravelPlannerService) {
        this.scenicSpotRepository = scenicSpotRepository;
        this.externalInfoService = externalInfoService;
        this.destinationResourceService = destinationResourceService;
        this.aiTravelPlannerService = aiTravelPlannerService;
    }

    public TravelPlanDto generate(TravelRequestDto request) {
        // 地图搜索或数据库只负责提供真实候选资源，最终选择和排程交给 AI 规划模块完成。
        DestinationResources resources = destinationResourceService.load(request);
        TravelPlanDto plan = aiTravelPlannerService.generate(request, resources);
        ExternalInfoDto externalInfo = externalInfoService.enrich(request, plan.getScenicSpots());
        plan.setExternalInfo(externalInfo);
        appendExternalInfoTips(plan, externalInfo);
        return plan;
    }

    public Map<String, List<String>> getOptions() {
        Map<String, List<String>> options = new HashMap<>();
        List<String> cities = scenicSpotRepository.findDistinctCities();
        options.put("cities", cities);
        options.put("peopleTypes", List.of("个人", "情侣", "家庭", "朋友", "团队"));
        options.put("arrivalTransports", List.of("飞机", "高铁", "火车", "自驾", "长途汽车"));
        options.put("cityTransports", List.of("地铁公交", "打车", "自驾", "步行优先", "少换乘"));
        options.put("travelStyles", List.of("特种兵式", "普通节奏", "慢节奏", "深度游", "省钱优先", "舒适优先"));
        options.put("scenicPreferences", List.of("自然风景", "历史文化", "博物馆", "亲子", "拍照打卡", "夜景", "休闲娱乐", "购物", "美食"));
        options.put("foodPreferences", List.of("本地特色", "清淡", "辣味", "小吃", "网红餐厅", "性价比高"));
        options.put("hotelPreferences", List.of("经济型", "舒适型", "高端型", "民宿", "靠近景区", "靠近地铁"));
        return options;
    }

    private void appendExternalInfoTips(TravelPlanDto plan, ExternalInfoDto externalInfo) {
        if (externalInfo == null) {
            return;
        }
        if (externalInfo.getWeatherSummary() != null && !externalInfo.getWeatherSummary().isBlank()) {
            plan.getTips().add("天气与穿衣：" + externalInfo.getWeatherSummary());
        }
        if (externalInfo.getRouteSummary() != null && !externalInfo.getRouteSummary().isBlank()) {
            plan.getTips().add("地图路线：" + externalInfo.getRouteSummary());
        }
    }
}
