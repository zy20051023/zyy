package com.travelassistant.model;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Transient;

@Entity
public class Hotel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String city;
    private String name;
    private String area;
    private String level;
    private int pricePerNight;
    @Transient
    private String externalPoiId;
    @Transient
    private String location;
    private String priceLabel;
    private String priceConfidence;
    private double rating;
    private String reason;

    public Hotel() {
    }

    public Hotel(String city, String name, String area, String level, int pricePerNight, double rating, String reason) {
        this.city = city;
        this.name = name;
        this.area = area;
        this.level = level;
        this.pricePerNight = pricePerNight;
        this.priceLabel = pricePerNight > 0 ? "约 " + pricePerNight + " 元/晚" : "价格待确认";
        this.priceConfidence = pricePerNight > 0 ? "ESTIMATED" : "UNKNOWN";
        this.rating = rating;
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

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public int getPricePerNight() {
        return pricePerNight;
    }

    public void setPricePerNight(int pricePerNight) {
        this.pricePerNight = pricePerNight;
    }

    public String getExternalPoiId() {
        return externalPoiId;
    }

    public void setExternalPoiId(String externalPoiId) {
        this.externalPoiId = externalPoiId;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getPriceLabel() {
        return priceLabel;
    }

    public void setPriceLabel(String priceLabel) {
        this.priceLabel = priceLabel;
    }

    public String getPriceConfidence() {
        return priceConfidence;
    }

    public void setPriceConfidence(String priceConfidence) {
        this.priceConfidence = priceConfidence;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
