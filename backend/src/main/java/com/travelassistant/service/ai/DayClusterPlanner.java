package com.travelassistant.service.ai;

import com.travelassistant.dto.TravelPlanDto;
import com.travelassistant.service.GeoFeatureService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class DayClusterPlanner {
    private final GeoFeatureService geoFeatureService;

    public DayClusterPlanner(GeoFeatureService geoFeatureService) {
        this.geoFeatureService = geoFeatureService;
    }

    public void refreshRouteSummaries(List<TravelPlanDto.DayPlan> dayPlans) {
        if (dayPlans == null) {
            return;
        }
        for (TravelPlanDto.DayPlan dayPlan : dayPlans) {
            if (dayPlan == null || dayPlan.getSchedule() == null || dayPlan.getSchedule().isEmpty()) {
                continue;
            }
            List<String> titles = dayPlan.getSchedule().stream()
                    .map(TravelPlanDto.ScheduleItem::getTitle)
                    .filter(StringUtils::hasText)
                    .limit(2)
                    .collect(Collectors.toList());
            if (titles.size() >= 2) {
                dayPlan.setRouteSummary(geoFeatureService.routeSummaryOf(titles.get(0), titles.get(1)));
            } else if (titles.size() == 1) {
                dayPlan.setRouteSummary(titles.get(0));
            }
        }
    }
}
