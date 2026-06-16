package com.travelassistant.service;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class GeoFeatureService {
    public String normalizeAreaToken(String scenicName, String area) {
        String scenic = normalize(scenicName);
        String areaText = normalize(area);
        for (String token : new String[]{"南门", "北门", "春熙路", "锦里", "文殊院", "天府广场", "金融城", "交子公园"}) {
            if (scenic.contains(token) || areaText.contains(token)) {
                return token;
            }
        }
        return StringUtils.hasText(areaText) ? areaText : scenic;
    }

    public int proximityScore(String scenicName, String area, String location) {
        String scenicArea = normalizeAreaToken(scenicName, scenicName);
        String foodArea = normalizeAreaToken("", area);
        if (StringUtils.hasText(scenicArea) && scenicArea.equals(foodArea)) {
            return 0;
        }
        if (StringUtils.hasText(location)) {
            return 1;
        }
        return 2;
    }

    public String routeSummaryOf(String scenicTitle, String mealTitle) {
        if (!StringUtils.hasText(mealTitle)) {
            return scenicTitle;
        }
        return scenicTitle + " -> " + mealTitle;
    }

    private String normalize(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "").trim();
    }
}
