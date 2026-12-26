package com.yatraflow.offer.coupon.controller;

import com.yatraflow.offer.coupon.dto.CouponRequest;
import com.yatraflow.offer.coupon.dto.CouponResponse;
import com.yatraflow.offer.coupon.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(
        name = "Coupon Management",
        description = "Admin APIs for managing coupons across Hotel, Flight and Train modules"
)
@SecurityRequirement(name = "bearAuth")
@Validated
@RestController
@RequestMapping("/api/v1/admin/coupons")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class CouponController {

    private final CouponService couponService;


    // CREATE COUPON

    @Operation(summary = "Create a new coupon")
    @PostMapping
    public  ResponseEntity<CouponResponse> createCoupon(@Valid  @RequestBody CouponRequest request){

        CouponResponse response = couponService.createCoupon(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // UPDATE COUPON

    @Operation(summary = "Update an existing coupon")
    @PutMapping("/{couponId}")
    public ResponseEntity<CouponResponse> updateCoupon(
            @PathVariable @Positive Long couponId,
            @Valid @RequestBody CouponRequest request
    ){
        return ResponseEntity.ok(couponService.updateCoupon(couponId, request));

    }


    // GET COUPON BY ID


    @Operation(summary = "Get coupon details by ID")
    @GetMapping("/{couponId}")
    public ResponseEntity<CouponResponse> getCouponById(
            @PathVariable @Positive Long couponId
    ) {
        return ResponseEntity.ok(
                couponService.getCouponById(couponId)
        );
    }


    // GET ALL COUPONS

    @Operation(summary = "Get all coupons with pagination")
    @GetMapping
    public ResponseEntity<PagedModel<CouponResponse>> getAllCoupons(
            Pageable pageable
    ) {
        return ResponseEntity.ok(
                new PagedModel<>(
                        couponService.getAllCoupons(pageable)
                )
        );
    }

    // ACTIVATE COUPON

    @Operation(summary = "Activate a coupon")
    @PatchMapping("/{couponId}/activate")
    public ResponseEntity<Void> activateCoupon(
            @PathVariable @Positive Long couponId
    ) {
        couponService.activateCoupon(couponId);

        return ResponseEntity.noContent().build();
    }

    // DEACTIVATE COUPON

    @Operation(summary = "Deactivate a coupon")
    @PatchMapping("/{couponId}/deactivate")
    public ResponseEntity<Void> deactivateCoupon(
            @PathVariable @Positive Long couponId
    ) {
        couponService.deactivateCoupon(couponId);

        return ResponseEntity.noContent().build();
    }

}
