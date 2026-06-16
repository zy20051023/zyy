package com.travelassistant.planning.candidate;

public class PlaceCandidate {
    private final String candidateId;
    private final String placeType;
    private final String sourceType;
    private final String city;
    private final String name;
    private final String normalizedName;
    private final String district;
    private final String businessArea;
    private final String location;
    private final String tags;
    private final double rating;
    private final int heat;
    private final int stayDurationHint;
    private final PriceInfo priceInfo;
    private final String sourceConfidence;
    private final String geoConfidence;

    public PlaceCandidate(String candidateId,
                          String placeType,
                          String sourceType,
                          String city,
                          String name,
                          String normalizedName,
                          String district,
                          String businessArea,
                          String location,
                          String tags,
                          double rating,
                          int heat,
                          int stayDurationHint,
                          PriceInfo priceInfo,
                          String sourceConfidence,
                          String geoConfidence) {
        this.candidateId = candidateId;
        this.placeType = placeType;
        this.sourceType = sourceType;
        this.city = city;
        this.name = name;
        this.normalizedName = normalizedName;
        this.district = district;
        this.businessArea = businessArea;
        this.location = location;
        this.tags = tags;
        this.rating = rating;
        this.heat = heat;
        this.stayDurationHint = stayDurationHint;
        this.priceInfo = priceInfo;
        this.sourceConfidence = sourceConfidence;
        this.geoConfidence = geoConfidence;
    }

    public String getCandidateId() {
        return candidateId;
    }

    public String getPlaceType() {
        return placeType;
    }

    public String getSourceType() {
        return sourceType;
    }

    public String getCity() {
        return city;
    }

    public String getName() {
        return name;
    }

    public String getNormalizedName() {
        return normalizedName;
    }

    public String getDistrict() {
        return district;
    }

    public String getBusinessArea() {
        return businessArea;
    }

    public String getLocation() {
        return location;
    }

    public String getTags() {
        return tags;
    }

    public double getRating() {
        return rating;
    }

    public int getHeat() {
        return heat;
    }

    public int getStayDurationHint() {
        return stayDurationHint;
    }

    public PriceInfo getPriceInfo() {
        return priceInfo;
    }

    public String getSourceConfidence() {
        return sourceConfidence;
    }

    public String getGeoConfidence() {
        return geoConfidence;
    }
}
