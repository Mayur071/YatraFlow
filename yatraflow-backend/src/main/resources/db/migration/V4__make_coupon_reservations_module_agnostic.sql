
-- =====================================================
-- 1. Add reservation module and booking reference
-- =====================================================

ALTER TABLE coupon_reservations
    ADD COLUMN module VARCHAR(30);

ALTER TABLE coupon_reservations
    ADD COLUMN booking_reference VARCHAR(50);


-- =====================================================
-- 2. Preserve existing hotel reservation references
-- =====================================================

UPDATE coupon_reservations cr
SET module = 'HOTEL',
    booking_reference = hb.booking_reference
    FROM hotel_booking hb
WHERE cr.booking_id = hb.id;


-- =====================================================
-- 3. Enforce required columns
-- =====================================================

ALTER TABLE coupon_reservations
    ALTER COLUMN module SET NOT NULL;

ALTER TABLE coupon_reservations
    ALTER COLUMN booking_reference SET NOT NULL;


-- =====================================================
-- 4. Replace hotel-specific booking constraint
-- =====================================================

ALTER TABLE coupon_reservations
DROP CONSTRAINT IF EXISTS uk_coupon_reservation_booking;

ALTER TABLE coupon_reservations
    DROP COLUMN booking_id CASCADE;

ALTER TABLE coupon_reservations
    ADD CONSTRAINT uk_coupon_reservation_module_booking
        UNIQUE (module, booking_reference);


-- =====================================================
-- 5. Ensure coupon reserved counter exists
-- =====================================================

ALTER TABLE coupons
    ADD COLUMN IF NOT EXISTS reserved_count INTEGER NOT NULL DEFAULT 0;

ALTER TABLE coupons
    ADD CONSTRAINT chk_coupon_reserved_count_non_negative
        CHECK (reserved_count >= 0);
