package com.travelassistant.model;

import com.travelassistant.scenicprice.model.ScenicTicketPriceStatus;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Transient;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Entity
public class ScenicSpot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String city;
    private String name;
    private String type;
    private String tags;
    private String address;
    private int ticketPrice;
    private String ticketPriceStatus;
    private String ticketPriceSource;
    private LocalDateTime ticketPriceVerifiedAt;
    private String ticketPriceRemark;
    private String externalPoiId;
    private double rating;
    private int heat;
    private int suggestedHours;
    private String reason;
    @Transient
    private String location;

    public ScenicSpot() {
        this.ticketPriceStatus = ScenicTicketPriceStatus.UNKNOWN.name();
    }

    public ScenicSpot(String city, String name, String type, String tags, String address,
                      int ticketPrice, double rating, int heat, int suggestedHours, String reason) {
        this.city = city;
        this.name = name;
        this.type = type;
        this.tags = tags;
        this.address = address;
        this.ticketPrice = ticketPrice;
        this.rating = rating;
        this.heat = heat;
        this.suggestedHours = suggestedHours;
        this.reason = reason;
        this.ticketPriceStatus = ticketPrice > 0
                ? ScenicTicketPriceStatus.APPROVED_PAID.name()
                : ScenicTicketPriceStatus.UNKNOWN.name();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public List<String> getTags() {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        // 数据库存储用逗号分隔标签，推荐算法使用列表做兴趣匹配。
        return Arrays.asList(tags.split(","));
    }

    public String getTagsText() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getTicketPrice() {
        return ticketPrice;
    }

    public void setTicketPrice(int ticketPrice) {
        this.ticketPrice = ticketPrice;
    }

    public String getTicketPriceStatus() {
        return ticketPriceStatus;
    }

    public void setTicketPriceStatus(String ticketPriceStatus) {
        this.ticketPriceStatus = ticketPriceStatus;
    }

    public ScenicTicketPriceStatus getTicketPriceStatusEnum() {
        if (ticketPriceStatus == null || ticketPriceStatus.isBlank()) {
            return ticketPrice > 0 ? ScenicTicketPriceStatus.APPROVED_PAID : ScenicTicketPriceStatus.UNKNOWN;
        }
        try {
            return ScenicTicketPriceStatus.valueOf(ticketPriceStatus);
        } catch (IllegalArgumentException ex) {
            return ticketPrice > 0 ? ScenicTicketPriceStatus.APPROVED_PAID : ScenicTicketPriceStatus.UNKNOWN;
        }
    }

    public String getTicketPriceSource() {
        return ticketPriceSource;
    }

    public void setTicketPriceSource(String ticketPriceSource) {
        this.ticketPriceSource = ticketPriceSource;
    }

    public LocalDateTime getTicketPriceVerifiedAt() {
        return ticketPriceVerifiedAt;
    }

    public void setTicketPriceVerifiedAt(LocalDateTime ticketPriceVerifiedAt) {
        this.ticketPriceVerifiedAt = ticketPriceVerifiedAt;
    }

    public String getTicketPriceRemark() {
        return ticketPriceRemark;
    }

    public void setTicketPriceRemark(String ticketPriceRemark) {
        this.ticketPriceRemark = ticketPriceRemark;
    }

    public String getExternalPoiId() {
        return externalPoiId;
    }

    public void setExternalPoiId(String externalPoiId) {
        this.externalPoiId = externalPoiId;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public int getHeat() {
        return heat;
    }

    public void setHeat(int heat) {
        this.heat = heat;
    }

    public int getSuggestedHours() {
        return suggestedHours;
    }

    public void setSuggestedHours(int suggestedHours) {
        this.suggestedHours = suggestedHours;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void markApprovedPaid(int price, String source, String remark) {
        this.ticketPrice = Math.max(1, price);
        this.ticketPriceStatus = ScenicTicketPriceStatus.APPROVED_PAID.name();
        this.ticketPriceSource = source;
        this.ticketPriceRemark = remark;
        this.ticketPriceVerifiedAt = LocalDateTime.now();
    }

    public void markApprovedFree(String source, String remark) {
        this.ticketPrice = 0;
        this.ticketPriceStatus = ScenicTicketPriceStatus.APPROVED_FREE.name();
        this.ticketPriceSource = source;
        this.ticketPriceRemark = remark;
        this.ticketPriceVerifiedAt = LocalDateTime.now();
    }

    public void markUnknown(String source, String remark) {
        this.ticketPrice = 0;
        this.ticketPriceStatus = ScenicTicketPriceStatus.UNKNOWN.name();
        this.ticketPriceSource = source;
        this.ticketPriceRemark = remark;
        this.ticketPriceVerifiedAt = LocalDateTime.now();
    }
}
