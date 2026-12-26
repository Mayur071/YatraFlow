
package com.yatraflow.customer.hotel.booking.dto.request;

import com.yatraflow.customer.hotel.booking.enums.BookingStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelBookingSearchRequest {

    @Size(max = 40, message = "Booking reference cannot exceed 40 characters")
    private String bookingReference;

    private BookingStatus status;

    private LocalDate checkInFrom;

    private LocalDate checkInTo;

    private LocalDate checkOutFrom;

    private LocalDate checkOutTo;

    @Min(value = 0, message = "Page cannot be negative")
    @Builder.Default
    private Integer page = 0;

    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = 50, message = "Page size cannot exceed 50")
    @Builder.Default
    private Integer size = 10;

    @Pattern(
            regexp = "createdAt|checkInDate|checkOutDate|totalAmount",
            message = "Unsupported sort field"
    )
    @Builder.Default
    private String sortBy = "createdAt";

    @Pattern(
            regexp = "(?i)ASC|DESC",
            message = "Sort direction must be ASC or DESC"
    )
    @Builder.Default
    private String direction = "DESC";
}
