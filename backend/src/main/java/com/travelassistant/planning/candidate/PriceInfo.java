package com.travelassistant.planning.candidate;

public class PriceInfo {
    private final Integer amountMin;
    private final Integer amountMax;
    private final String label;
    private final String confidence;
    private final String source;

    public PriceInfo(Integer amountMin, Integer amountMax, String label, String confidence, String source) {
        this.amountMin = amountMin;
        this.amountMax = amountMax;
        this.label = label;
        this.confidence = confidence;
        this.source = source;
    }

    public Integer getAmountMin() {
        return amountMin;
    }

    public Integer getAmountMax() {
        return amountMax;
    }

    public String getLabel() {
        return label;
    }

    public String getConfidence() {
        return confidence;
    }

    public String getSource() {
        return source;
    }
}
