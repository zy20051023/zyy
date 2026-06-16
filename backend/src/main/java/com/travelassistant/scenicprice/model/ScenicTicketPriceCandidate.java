package com.travelassistant.scenicprice.model;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "scenic_ticket_price_candidate")
public class ScenicTicketPriceCandidate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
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

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (reviewStatus == null || reviewStatus.isBlank()) {
            reviewStatus = ScenicTicketPriceReviewStatus.PENDING.name();
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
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

    public ScenicTicketPriceReviewStatus getReviewStatusEnum() {
        if (reviewStatus == null || reviewStatus.isBlank()) {
            return ScenicTicketPriceReviewStatus.PENDING;
        }
        try {
            return ScenicTicketPriceReviewStatus.valueOf(reviewStatus);
        } catch (IllegalArgumentException ex) {
            return ScenicTicketPriceReviewStatus.PENDING;
        }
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
