package com.yatraflow.customer.hotel.booking.entity;

import com.yatraflow.admin.hotel.entity.HotelRoomType;
import com.yatraflow.customer.hotel.booking.enums.BookingStatus;
import com.yatraflow.customer.hotel.booking.enums.PaymentStatus;
import com.yatraflow.user.entity.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "hotel_booking",
        indexes = {
                @Index(name = "idx_hotel_booking_user", columnList = "user_id"),
                @Index(name = "idx_hotel_booking_room_type", columnList = "room_type_id"),
                @Index(name = "idx_hotel_booking_status", columnList = "booking_status"),
                @Index(name = "idx_hotel_booking_expiry", columnList = "booking_status, hold_expires_at")

        },
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_hotel_booking_reference",
                        columnNames = "booking_reference"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HotelBooking {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "booking_reference",
            nullable = false,
            unique = true,
            length = 40

    )
    private String bookingReference;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private HotelRoomType roomType;

    // Stay details

    @NotNull
    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;

    @NotNull
    @Column(name = "check_out_date", nullable = false)
    private LocalDate checkOutDate;

    @NotNull
    @Min(1)
    @Column(name = "total_nights", nullable = false)
    private Integer totalNights;

    // Guest details

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer adults;

    @NotNull
    @Min(0)
    @Column(nullable = false)
    private Integer children;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer rooms;

    // Pricing snapshot - INR for current release

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "room_base_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal roomBasePrice;

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "extra_adult_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal extraAdultPrice;

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "extra_child_charges", nullable = false, precision = 14, scale = 2)
    private BigDecimal extraChildCharges;

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "gross_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal grossAmount;

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "discount_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal discountAmount;

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "taxable_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxableAmount;

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "tax_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxAmount;

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "platform_fee_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal platformFeeAmount;

    @NotNull
    @DecimalMin("0.00")
    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "currency", nullable = false, length = 3)
    @Builder.Default
    private String currency = "INR";

    // Coupon snapshot

    @Column(name = "coupon_id")
    private Long couponId;

    @Column(name = "coupon_code", length = 50)
    private String couponCode;

    // Booking and payment lifecycle

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "booking_status", nullable = false, length = 30)
    @Builder.Default
    private BookingStatus bookingStatus = BookingStatus.PENDING_PAYMENT;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    // Temporary inventory reservation expiry.

    @Column(name = "hold_expires_at")
    private Instant holdExpiresAt;

    // Payment gateway reference, populated after payment initiation.

    @Column(name = "payment_reference", length = 150)
    private String paymentReference;

    // Lifecycle timestamps

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Optimistic concurrency protection for booking state changes.

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
