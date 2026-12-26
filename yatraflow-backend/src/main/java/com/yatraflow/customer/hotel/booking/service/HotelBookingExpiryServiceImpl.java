
package com.yatraflow.customer.hotel.booking.service;

import com.yatraflow.customer.hotel.booking.entity.HotelBooking;
import com.yatraflow.customer.hotel.booking.enums.BookingStatus;
import com.yatraflow.customer.hotel.booking.repository.HotelBookingRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HotelBookingExpiryServiceImpl
        implements HotelBookingExpiryService {

    private final HotelBookingRepository bookingRepository;

    private final HotelBookingExpiryProcessor expiryProcessor;

    private static final int BATCH_SIZE = 100;


    @Override
    @Transactional(readOnly = true)
    public int expirePendingBookings() {

        Instant now = Instant.now();

        List<HotelBooking> expiredCandidates =
                bookingRepository
                        .findTop100ByBookingStatusAndHoldExpiresAtLessThanEqualOrderByHoldExpiresAtAsc(
                                BookingStatus.PENDING_PAYMENT,
                                now
                        );

        if (expiredCandidates.isEmpty()) {
            log.debug("No expired hotel booking holds found.");
            return 0;
        }

        log.info(
                "Hotel booking expiry batch started. candidates={}, batchSize={}",
                expiredCandidates.size(),
                BATCH_SIZE
        );

        int expiredCount = 0;
        int failedCount = 0;

        for (HotelBooking candidate : expiredCandidates) {

            String bookingReference = candidate.getBookingReference();

            try {

                boolean expired =
                        expiryProcessor.expireBooking(bookingReference);

                if (expired) {
                    expiredCount++;
                }

            } catch (Exception exception) {

                failedCount++;

                /*
                 * One failed booking must not prevent other
                 * bookings in the batch from being processed.
                 */
                log.error(
                        "Failed to expire hotel booking. reference={}",
                        bookingReference,
                        exception
                );
            }
        }

        log.info(
                "Hotel booking expiry batch completed. candidates={}, expired={}, failed={}",
                expiredCandidates.size(),
                expiredCount,
                failedCount
        );

        return expiredCount;
    }
}
