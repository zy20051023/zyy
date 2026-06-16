package com.travelassistant.scenicprice.dto;

public class AdminScenicTicketPriceManualUpdateRequest {
    private Integer ticketPrice;
    private String ticketPriceStatus;
    private String note;

    public Integer getTicketPrice() {
        return ticketPrice;
    }

    public void setTicketPrice(Integer ticketPrice) {
        this.ticketPrice = ticketPrice;
    }

    public String getTicketPriceStatus() {
        return ticketPriceStatus;
    }

    public void setTicketPriceStatus(String ticketPriceStatus) {
        this.ticketPriceStatus = ticketPriceStatus;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
