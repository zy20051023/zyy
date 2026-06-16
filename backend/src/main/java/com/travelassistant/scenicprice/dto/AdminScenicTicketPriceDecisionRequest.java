package com.travelassistant.scenicprice.dto;

public class AdminScenicTicketPriceDecisionRequest {
    private Integer approvedPrice;
    private boolean free;
    private String note;

    public Integer getApprovedPrice() {
        return approvedPrice;
    }

    public void setApprovedPrice(Integer approvedPrice) {
        this.approvedPrice = approvedPrice;
    }

    public boolean isFree() {
        return free;
    }

    public void setFree(boolean free) {
        this.free = free;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
