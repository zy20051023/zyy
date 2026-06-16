package com.travelassistant.service;

import com.travelassistant.dto.TravelRequestDto;
import com.travelassistant.model.ScenicSpot;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class ScenicNeedMatcher {
    private static final List<String> POSITIVE_MARKERS = List.of(
            "一定要去", "必须去", "希望去", "想去", "要去", "想玩", "想看", "打卡", "安排", "参观", "游览"
    );
    private static final List<String> POSITIVE_CONTEXT_MARKERS = List.of(
            "别漏掉", "不要漏掉", "不能漏掉", "别忘了", "别忘", "不要忘了", "必须有", "一定要有", "不能少", "不可少",
            "加进去", "加入行程", "放进行程", "安排进去"
    );
    private static final List<String> KNOWN_SCENIC_ALIASES = List.of("迪士尼", "Disney", "环球影城", "长隆");
    private static final List<String> GENERIC_TERMS = List.of(
            "景点", "旅游景点", "风景名胜", "景区", "公园", "乐园", "博物馆", "寺庙", "古城", "古镇",
            "自然风景", "历史文化", "休闲娱乐", "美食", "购物", "亲子", "夜景", "拍照打卡", "花钱", "付费"
    );
    private static final List<String> GENERIC_SUFFIXES = List.of(
            "遗址博物馆", "主题乐园", "风景名胜区", "风景区", "博物馆", "景区", "公园", "乐园", "寺庙", "遗址"
    );
    private static final List<String> TERM_STOP_PHRASES = List.of(
            "规划里面", "规划里", "规划中", "行程里面", "行程里", "路线里面", "路线里",
            "必须有", "一定要有", "要有", "不能少", "不可少", "必须安排", "一定安排",
            "安排进去", "放进去", "加进去", "加入"
    );

    private ScenicNeedMatcher() {
    }

    // 从用户自由补充说明中提取点名景点，用于让地图搜索先找用户真正想去的地方。
    public static List<String> keywordsFromSpecialNeeds(String specialNeeds) {
        String compactNeeds = compact(specialNeeds);
        if (!StringUtils.hasText(compactNeeds)) {
            return List.of();
        }
        Set<String> keywords = new LinkedHashSet<>();
        String lowerNeeds = compactNeeds.toLowerCase(Locale.ROOT);
        for (String alias : KNOWN_SCENIC_ALIASES) {
            if (lowerNeeds.contains(alias.toLowerCase(Locale.ROOT))) {
                keywords.add("Disney".equals(alias) ? "迪士尼" : alias);
            }
        }

        String normalizedNeeds = compactNeeds.replaceAll("[，。；;,.、!！?？]", " ");
        for (String marker : POSITIVE_MARKERS) {
            int start = 0;
            while (start < normalizedNeeds.length()) {
                int index = normalizedNeeds.indexOf(marker, start);
                if (index < 0) {
                    break;
                }
                if (!isNegatedMarker(normalizedNeeds, index)) {
                    collectTermsAfterMarker(keywords, normalizedNeeds.substring(index + marker.length()));
                }
                start = index + marker.length();
            }
        }
        return new ArrayList<>(keywords);
    }

    // 在候选景点里找出用户明确点名的真实地点，后续行程会把它作为硬约束优先保留。
    public static List<ScenicSpot> requestedScenicSpots(TravelRequestDto request, List<ScenicSpot> candidates) {
        String needs = compact(request.getSpecialNeeds());
        if (!StringUtils.hasText(needs) || candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        String city = request.getDestinationCity();
        List<String> keywords = keywordsFromSpecialNeeds(request.getSpecialNeeds());
        boolean hasPositiveIntent = containsPositiveIntent(needs);
        return candidates.stream()
                .filter(spot -> isRequestedSpot(needs, city, spot, keywords, hasPositiveIntent))
                .collect(Collectors.toList());
    }

    private static void collectTermsAfterMarker(Set<String> keywords, String tail) {
        String candidateText = tail
                .replaceAll("(其他.*|都可以.*|都行.*|随意.*)$", "")
                .replaceAll("(以及|还有|并且|和|与|都|也|再|顺便)", " ");
        for (String token : candidateText.split("\\s+")) {
            String term = cleanTerm(token);
            if (isLikelyScenicKeyword(term)) {
                keywords.add(term);
            }
        }
    }

    private static String cleanTerm(String value) {
        String text = value == null ? "" : value.trim()
                .replaceAll("^(一下|一下子|去|玩|看|参观|游览|打卡|安排)", "")
                .replaceAll("(都想去|也想去|想去|要去|都可以|都行|随意)$", "");
        return trimAtStopPhrase(text);
    }

    private static String trimAtStopPhrase(String value) {
        String text = value == null ? "" : value.trim();
        int stopIndex = -1;
        for (String phrase : TERM_STOP_PHRASES) {
            int index = text.indexOf(phrase);
            if (index >= 0 && (stopIndex < 0 || index < stopIndex)) {
                stopIndex = index;
            }
        }
        return stopIndex < 0 ? text : text.substring(0, stopIndex).trim();
    }

    private static boolean isRequestedSpot(String needs,
                                           String city,
                                           ScenicSpot spot,
                                           List<String> keywords,
                                           boolean hasPositiveIntent) {
        String spotName = compact(spot.getName());
        if (!StringUtils.hasText(spotName)) {
            return false;
        }
        for (String alias : scenicAliases(city, spotName)) {
            if (hasPositiveIntent && needs.contains(alias) && !isNegatedNearTerm(needs, alias)) {
                return true;
            }
        }
        for (String keyword : keywords) {
            if (!isNegatedNearTerm(needs, keyword) && matchesScenicTerm(city, keyword, spotName)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesScenicTerm(String city, String keyword, String spotName) {
        String term = compact(keyword);
        if (!isLikelyScenicKeyword(term)) {
            return false;
        }
        for (String alias : scenicAliases(city, spotName)) {
            if (alias.contains(term) || term.contains(alias) || hasMeaningfulOverlap(alias, term)) {
                return true;
            }
        }
        return false;
    }

    private static Set<String> scenicAliases(String city, String spotName) {
        Set<String> aliases = new LinkedHashSet<>();
        addAlias(aliases, spotName);
        String cityText = compact(city);
        if (StringUtils.hasText(cityText) && spotName.startsWith(cityText)) {
            addAlias(aliases, spotName.substring(cityText.length()));
        }
        addAlias(aliases, stripGenericSuffix(spotName));
        for (String alias : KNOWN_SCENIC_ALIASES) {
            if (spotName.toLowerCase(Locale.ROOT).contains(alias.toLowerCase(Locale.ROOT))) {
                addAlias(aliases, "Disney".equals(alias) ? "迪士尼" : alias);
            }
        }
        return aliases;
    }

    private static void addAlias(Set<String> aliases, String value) {
        String alias = compact(value);
        if (isLikelyScenicKeyword(alias)) {
            aliases.add(alias);
        }
        String stripped = stripGenericSuffix(alias);
        if (isLikelyScenicKeyword(stripped)) {
            aliases.add(stripped);
        }
    }

    private static String stripGenericSuffix(String value) {
        String text = compact(value);
        boolean changed;
        do {
            changed = false;
            for (String suffix : GENERIC_SUFFIXES) {
                if (text.endsWith(suffix) && text.length() > suffix.length() + 1) {
                    text = text.substring(0, text.length() - suffix.length());
                    changed = true;
                }
            }
        } while (changed);
        return text;
    }

    private static boolean hasMeaningfulOverlap(String left, String right) {
        String shorter = left.length() <= right.length() ? left : right;
        String longer = left.length() <= right.length() ? right : left;
        int maxSize = Math.min(shorter.length(), 8);
        for (int size = maxSize; size >= 3; size--) {
            for (int index = 0; index <= shorter.length() - size; index++) {
                String token = shorter.substring(index, index + size);
                if (!GENERIC_TERMS.contains(token) && longer.contains(token)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean containsPositiveIntent(String needs) {
        for (String marker : POSITIVE_MARKERS) {
            if (needs.contains(marker)) {
                return true;
            }
        }
        for (String marker : POSITIVE_CONTEXT_MARKERS) {
            if (needs.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isNegatedMarker(String text, int markerIndex) {
        int fromIndex = Math.max(0, markerIndex - 3);
        String prefix = text.substring(fromIndex, markerIndex);
        return prefix.contains("不") || prefix.contains("别");
    }

    private static boolean isNegatedNearTerm(String needs, String term) {
        return needs.contains("不想去" + term)
                || needs.contains("不去" + term)
                || needs.contains("不要去" + term)
                || needs.contains("别去" + term)
                || needs.contains("别安排" + term)
                || needs.contains(term + "不想去")
                || needs.contains(term + "不去");
    }

    private static boolean isLikelyScenicKeyword(String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        String text = compact(value);
        return text.length() >= 2
                && text.length() <= 20
                && !GENERIC_TERMS.contains(text)
                && !text.contains("少走路")
                && !text.contains("清淡")
                && !text.contains("预算")
                && !text.contains("酒店");
    }

    private static String compact(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "").trim();
    }
}
