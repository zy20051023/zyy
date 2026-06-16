package com.travelassistant.scenicprice.dto;

import com.travelassistant.scenicprice.model.ScenicTicketPriceCandidate;

import java.time.LocalDateTime;

public class AdminScenicTicketPriceCandidateDto {
    private Long id;
    private Long scenicSpotId;
    private String city;
    private String spotName;
    private String amapPoiId;
    private String amapType;
    private String address;
    private String location;
    private Integer candidatePrice;
    private String candidatePriceType;
    private int confidenceScore;
    private int eligibilityScore;
    private String reviewStatus;
    private String reviewNote;
    private String rawSourceText;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime reviewedAt;

    public static AdminScenicTicketPriceCandidateDto from(ScenicTicketPriceCandidate candidate) {
        AdminScenicTicketPriceCandidateDto dto = new AdminScenicTicketPriceCandidateDto();
        dto.setId(candidate.getId());
        dto.setScenicSpotId(candidate.getScenicSpotId());
        dto.setCity(candidate.getCity());
        dto.setSpotName(candidate.getSpotName());
        dto.setAmapPoiId(candidate.getAmapPoiId());
        dto.setAmapType(candidate.getAmapType());
        dto.setAddress(candidate.getAddress());
        dto.setLocation(candidate.getLocation());
        dto.setCandidatePrice(candidate.getCandidatePrice());
        dto.setCandidatePriceType(candidate.getCandidatePriceType());
        dto.setConfidenceScore(candidate.getConfidenceScore());
        dto.setEligibilityScore(candidate.getEligibilityScore());
        dto.setReviewStatus(candidate.getReviewStatus());
        dto.setReviewNote(candidate.getReviewNote());
        dto.setRawSourceText(candidate.getRawSourceText());
        dto.setCreatedAt(candidate.getCreatedAt());
        dto.setUpdatedAt(candidate.getUpdatedAt());
        dto.setReviewedAt(candidate.getReviewedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getScenicSpotId() {
        return scenicSpotId;
    }

    public void setScenicSpotId(Long scenicSpotId) {
        this.scenicSpotId = scenicSpotId;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getSpotName() {
        return spotName;
    }

    public void setSpotName(String spotName) {
        this.spotName = spotName;
    }

    public String getAmapPoiId() {
        return amapPoiId;
    }

    public void setAmapPoiId(String amapPoiId) {
        this.amapPoiId = amapPoiId;
    }

    public String getAmapType() {
        return amapType;
    }

    public void setAmapType(String amapType) {
        this.amapType = amapType;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Integer getCandidatePrice() {
        return candidatePrice;
    }

    public void setCandidatePrice(Integer candidatePrice) {
        this.candidatePrice = candidatePrice;
    }

    public String getCandidatePriceType() {
        return candidatePriceType;
    }

    public void setCandidatePriceType(String candidatePriceType) {
        this.candidatePriceType = candidatePriceType;
    }

    public int getConfidenceScore() {
        return confidenceScore;
    }

    public void setConfidenceScore(int confidenceScore) {
        this.confidenceScore = confidenceScore;
    }

    public int getEligibilityScore() {
        return eligibilityScore;
    }

    public void setEligibilityScore(int eligibilityScore) {
        this.eligibilityScore = eligibilityScore;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public void setReviewNote(String reviewNote) {
        this.reviewNote = reviewNote;
    }

    public String getRawSourceText() {
        return rawSourceText;
    }

    public void setRawSourceText(String rawSourceText) {
        this.rawSourceText = rawSourceText;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }
}
