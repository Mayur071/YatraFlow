package com.yatraflow.customer.hotel.booking.scheduler;

import com.yatraflow.customer.hotel.booking.service.HotelBookingExpiryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class HotelBookingScheduler {

    private final HotelBookingExpiryService expiryService;

    @Scheduled(
            fixedDelayString = "${yatraflow.hotel.booking.expiry-interval:30000}"
    )
    public void expirePendingBookings() {

        log.debug("Hotel booking expiry scheduler started.");

        try {
            int expiredCount = expiryService.expirePendingBookings();

            if (expiredCount > 0) {
                log.info(
                        "Hotel booking expiry scheduler completed. expiredBookings={}",
                        expiredCount
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Hotel booking expiry scheduler failed.",
                    exception
            );
        }
    }
}