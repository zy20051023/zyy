package com.travelassistant.scenicprice.service;

import com.travelassistant.audit.service.AuditLogService;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.repository.ScenicSpotRepository;
import com.travelassistant.scenicprice.dto.AdminScenicTicketPriceCandidateDto;
import com.travelassistant.scenicprice.dto.AdminScenicTicketPriceDecisionRequest;
import com.travelassistant.scenicprice.dto.AdminScenicTicketPriceManualUpdateRequest;
import com.travelassistant.scenicprice.model.ScenicTicketPriceCandidate;
import com.travelassistant.scenicprice.model.ScenicTicketPriceReviewStatus;
import com.travelassistant.scenicprice.model.ScenicTicketPriceStatus;
import com.travelassistant.scenicprice.repository.ScenicTicketPriceCandidateRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ScenicTicketPriceService {
    private static final int MIN_ELIGIBILITY_SCORE = 6;

    private final ScenicSpotRepository scenicSpotRepository;
    private final ScenicTicketPriceCandidateRepository candidateRepository;
    private final AuditLogService auditLogService;

    public ScenicTicketPriceService(ScenicSpotRepository scenicSpotRepository,
                                    ScenicTicketPriceCandidateRepository candidateRepository,
                                    AuditLogService auditLogService) {
        this.scenicSpotRepository = scenicSpotRepository;
        this.candidateRepository = candidateRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public void collectCandidate(String city, Map<String, Object> poi, ScenicSpot matchedSpot) {
        String spotName = text(poi.get("name"));
        if (!StringUtils.hasText(city) || !StringUtils.hasText(spotName)) {
            return;
        }
        int candidatePrice = candidatePrice(poi);
        int score = eligibilityScore(poi, matchedSpot, candidatePrice);
        if (score < MIN_ELIGIBILITY_SCORE) {
            return;
        }
        Optional<ScenicTicketPriceCandidate> existing = candidateRepository
                .findFirstByCityAndSpotNameAndReviewStatusOrderByUpdatedAtDesc(city, spotName,
                        ScenicTicketPriceReviewStatus.PENDING.name());
        ScenicTicketPriceCandidate candidate = existing.orElseGet(ScenicTicketPriceCandidate::new);
        candidate.setCity(city);
        candidate.setSpotName(spotName);
        candidate.setScenicSpotId(matchedSpot == null ? null : matchedSpot.getId());
        candidate.setAmapPoiId(text(poi.get("id")));
        candidate.setAmapType(text(poi.get("type")));
        candidate.setAddress(text(poi.get("address")));
        candidate.setLocation(text(poi.get("location")));
        candidate.setCandidatePrice(candidatePrice > 0 ? candidatePrice : null);
        candidate.setCandidatePriceType("AMAP_BIZ_EXT_COST");
        candidate.setConfidenceScore(confidenceScore(candidatePrice, poi));
        candidate.setEligibilityScore(score);
        candidate.setReviewStatus(ScenicTicketPriceReviewStatus.PENDING.name());
        candidate.setRawSourceText(buildRawSourceText(poi, candidatePrice));
        candidateRepository.save(candidate);
    }

    @Transactional(readOnly = true)
    public List<AdminScenicTicketPriceCandidateDto> listCandidates(String reviewStatus, String city, String keyword) {
        String normalizedStatus = normalizeReviewStatus(reviewStatus);
        List<ScenicTicketPriceCandidate> items;
        boolean hasCity = StringUtils.hasText(city);
        boolean hasKeyword = StringUtils.hasText(keyword);
        if (hasCity && hasKeyword) {
            items = candidateRepository.findByReviewStatusAndCityContainingIgnoreCaseAndSpotNameContainingIgnoreCaseOrderByEligibilityScoreDescCreatedAtDesc(
                    normalizedStatus, city.trim(), keyword.trim());
        } else if (hasCity) {
            items = candidateRepository.findByReviewStatusAndCityContainingIgnoreCaseOrderByEligibilityScoreDescCreatedAtDesc(
                    normalizedStatus, city.trim());
        } else if (hasKeyword) {
            items = candidateRepository.findByReviewStatusAndSpotNameContainingIgnoreCaseOrderByEligibilityScoreDescCreatedAtDesc(
                    normalizedStatus, keyword.trim());
        } else {
            items = candidateRepository.findByReviewStatusOrderByEligibilityScoreDescCreatedAtDesc(normalizedStatus);
        }
        return items.stream().map(AdminScenicTicketPriceCandidateDto::from).collect(Collectors.toList());
    }

    @Transactional
    public AdminScenicTicketPriceCandidateDto approveCandidate(Long candidateId, AdminScenicTicketPriceDecisionRequest request) {
        ScenicTicketPriceCandidate candidate = findCandidate(candidateId);
        ScenicSpot spot = findTargetSpot(candidate);
        String note = safeText(request.getNote());
        if (request.isFree()) {
            spot.markApprovedFree("AMAP_CANDIDATE", note);
        } else {
            int approvedPrice = request.getApprovedPrice() == null ? 0 : request.getApprovedPrice();
            if (approvedPrice <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写大于 0 的确认票价，或直接标记为免费。");
            }
            spot.markApprovedPaid(approvedPrice, "AMAP_CANDIDATE", note);
        }
        if (StringUtils.hasText(candidate.getAmapPoiId()) && !StringUtils.hasText(spot.getExternalPoiId())) {
            spot.setExternalPoiId(candidate.getAmapPoiId());
        }
        scenicSpotRepository.save(spot);
        candidate.setReviewStatus(ScenicTicketPriceReviewStatus.APPROVED.name());
        candidate.setReviewNote(note);
        candidate.setReviewedAt(LocalDateTime.now());
        ScenicTicketPriceCandidate saved = candidateRepository.save(candidate);
        auditLogService.record("scenic_ticket_price_candidate.approve", "scenic_ticket_price_candidate", saved.getId(),
                "spot=" + saved.getSpotName() + ", city=" + saved.getCity() + ", scenicSpotId=" + spot.getId());
        return AdminScenicTicketPriceCandidateDto.from(saved);
    }

    @Transactional
    public AdminScenicTicketPriceCandidateDto rejectCandidate(Long candidateId, AdminScenicTicketPriceDecisionRequest request) {
        ScenicTicketPriceCandidate candidate = findCandidate(candidateId);
        candidate.setReviewStatus(ScenicTicketPriceReviewStatus.REJECTED.name());
        candidate.setReviewNote(safeText(request.getNote()));
        candidate.setReviewedAt(LocalDateTime.now());
        ScenicTicketPriceCandidate saved = candidateRepository.save(candidate);
        auditLogService.record("scenic_ticket_price_candidate.reject", "scenic_ticket_price_candidate", saved.getId(),
                "spot=" + saved.getSpotName() + ", city=" + saved.getCity());
        return AdminScenicTicketPriceCandidateDto.from(saved);
    }

    @Transactional
    public ScenicSpot updateScenicSpotTicketPrice(Long scenicSpotId, AdminScenicTicketPriceManualUpdateRequest request) {
        ScenicSpot spot = scenicSpotRepository.findById(scenicSpotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scenic spot not found"));
        ScenicTicketPriceStatus status = parseStatus(request.getTicketPriceStatus());
        String note = safeText(request.getNote());
        if (status == ScenicTicketPriceStatus.APPROVED_FREE) {
            spot.markApprovedFree("MANUAL", note);
        } else if (status == ScenicTicketPriceStatus.APPROVED_PAID) {
            int price = request.getTicketPrice() == null ? 0 : request.getTicketPrice();
            if (price <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "已确认付费景点必须填写大于 0 的票价。");
            }
            spot.markApprovedPaid(price, "MANUAL", note);
        } else {
            spot.markUnknown("MANUAL", note);
        }
        ScenicSpot saved = scenicSpotRepository.save(spot);
        auditLogService.record("scenic_spot.ticket_price.update", "scenic_spot", saved.getId(),
                "spot=" + saved.getName() + ", city=" + saved.getCity() + ", status=" + saved.getTicketPriceStatus());
        return saved;
    }

    public ScenicSpot matchExistingSpot(String city, String spotName) {
        if (!StringUtils.hasText(city) || !StringUtils.hasText(spotName)) {
            return null;
        }
        return scenicSpotRepository.findFirstByCityAndName(city.trim(), spotName.trim())
                .or(() -> scenicSpotRepository.findByCity(city.trim()).stream()
                        .filter(item -> normalize(item.getName()).equals(normalize(spotName)))
                        .findFirst())
                .orElse(null);
    }

    private ScenicTicketPriceCandidate findCandidate(Long candidateId) {
        return candidateRepository.findById(candidateId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket price candidate not found"));
    }

    private ScenicSpot findTargetSpot(ScenicTicketPriceCandidate candidate) {
        if (candidate.getScenicSpotId() != null) {
            return scenicSpotRepository.findById(candidate.getScenicSpotId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Matched scenic spot not found"));
        }
        ScenicSpot matched = matchExistingSpot(candidate.getCity(), candidate.getSpotName());
        if (matched == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "候选景点尚未匹配到本地景点，暂时不能审核通过。请先补齐种子景点或手工维护。"
            );
        }
        return matched;
    }

    private int eligibilityScore(Map<String, Object> poi, ScenicSpot matchedSpot, int candidatePrice) {
        String name = text(poi.get("name"));
        String type = text(poi.get("type"));
        String address = text(poi.get("address"));
        String location = text(poi.get("location"));
        String text = (name + " " + type).toLowerCase(Locale.ROOT);
        int score = 0;
        if (containsAny(text, "景区", "乐园", "海洋馆", "动物园", "博物馆", "遗址", "古城", "索道", "寺", "庙", "宫", "陵", "洞")) {
            score += 3;
        }
        if (candidatePrice > 0) {
            score += 2;
        }
        if (StringUtils.hasText(address)) {
            score += 1;
        }
        if (StringUtils.hasText(location)) {
            score += 1;
        }
        if (readRating(poi) > 0) {
            score += 1;
        }
        if (matchedSpot != null && matchedSpot.getTicketPriceStatusEnum() == ScenicTicketPriceStatus.UNKNOWN) {
            score += 2;
        }
        if (containsAny(text, "公园", "广场", "步行街", "商圈", "街区")) {
            score -= 2;
        }
        return score;
    }

    private int confidenceScore(int candidatePrice, Map<String, Object> poi) {
        int score = 0;
        if (candidatePrice > 0) {
            score += 50;
        }
        if (readRating(poi) > 0) {
            score += 20;
        }
        if (StringUtils.hasText(text(poi.get("address")))) {
            score += 15;
        }
        if (StringUtils.hasText(text(poi.get("location")))) {
            score += 15;
        }
        return score;
    }

    @SuppressWarnings("unchecked")
    private int candidatePrice(Map<String, Object> poi) {
        Object bizExt = poi.get("biz_ext");
        if (bizExt instanceof Map) {
            String cost = text(((Map<String, Object>) bizExt).get("cost"));
            if (StringUtils.hasText(cost) && !"[]".equals(cost)) {
                try {
                    return Math.max(0, (int) Math.round(Double.parseDouble(cost)));
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }
        }
        String cost = text(poi.get("cost"));
        if (StringUtils.hasText(cost)) {
            try {
                return Math.max(0, (int) Math.round(Double.parseDouble(cost)));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    @SuppressWarnings("unchecked")
    private double readRating(Map<String, Object> poi) {
        Object bizExt = poi.get("biz_ext");
        if (bizExt instanceof Map) {
            String rating = text(((Map<String, Object>) bizExt).get("rating"));
            if (StringUtils.hasText(rating)) {
                try {
                    return Double.parseDouble(rating);
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }
        }
        String rating = text(poi.get("rating"));
        if (StringUtils.hasText(rating)) {
            try {
                return Double.parseDouble(rating);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private ScenicTicketPriceStatus parseStatus(String statusText) {
        if (!StringUtils.hasText(statusText)) {
            return ScenicTicketPriceStatus.UNKNOWN;
        }
        try {
            return ScenicTicketPriceStatus.valueOf(statusText.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不支持的票价状态：" + statusText);
        }
    }

    private String normalizeReviewStatus(String statusText) {
        if (!StringUtils.hasText(statusText)) {
            return ScenicTicketPriceReviewStatus.PENDING.name();
        }
        try {
            return ScenicTicketPriceReviewStatus.valueOf(statusText.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException ex) {
            return ScenicTicketPriceReviewStatus.PENDING.name();
        }
    }

    private String buildRawSourceText(Map<String, Object> poi, int candidatePrice) {
        return "type=" + text(poi.get("type"))
                + ", address=" + text(poi.get("address"))
                + ", location=" + text(poi.get("location"))
                + ", cost=" + candidatePrice;
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return safeText(value).replaceAll("[\\s（）()【】\\[\\]·•]", "").toLowerCase(Locale.ROOT);
    }

    private String text(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value).trim();
        return "[]".equals(text) ? "" : text;
    }

    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }
}
