package com.travelassistant.model;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Transient;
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
    private double rating;
    private int heat;
    private int suggestedHours;
    private String reason;
    @Transient
    private String location;

    public ScenicSpot() {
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
}
