package com.travelassistant.scenicprice.service;

import com.travelassistant.model.ScenicSpot;
import com.travelassistant.scenicprice.model.ScenicTicketPriceStatus;
import org.springframework.stereotype.Component;

@Component
public class ScenicTicketPriceViewMapper {
    public ScenicTicketPriceView toView(ScenicSpot spot) {
        ScenicTicketPriceStatus status = spot.getTicketPriceStatusEnum();
        if (status == ScenicTicketPriceStatus.APPROVED_PAID && spot.getTicketPrice() > 0) {
            return new ScenicTicketPriceView(spot.getTicketPrice(), true, "门票约 " + spot.getTicketPrice() + " 元");
        }
        if (status == ScenicTicketPriceStatus.APPROVED_FREE) {
            return new ScenicTicketPriceView(0, true, "免费开放");
        }
        return new ScenicTicketPriceView(0, false, "门票待确认");
    }

    public static class ScenicTicketPriceView {
        private final int ticketPrice;
        private final boolean ticketPriceKnown;
        private final String ticketPriceLabel;

        public ScenicTicketPriceView(int ticketPrice, boolean ticketPriceKnown, String ticketPriceLabel) {
            this.ticketPrice = ticketPrice;
            this.ticketPriceKnown = ticketPriceKnown;
            this.ticketPriceLabel = ticketPriceLabel;
        }

        public int getTicketPrice() {
            return ticketPrice;
        }

        public boolean isTicketPriceKnown() {
            return ticketPriceKnown;
        }

        public String getTicketPriceLabel() {
            return ticketPriceLabel;
        }
    }
}
