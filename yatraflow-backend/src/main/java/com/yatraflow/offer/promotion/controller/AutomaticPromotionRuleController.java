
package com.yatraflow.offer.promotion.controller;

import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleRequest;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleResponse;
import com.yatraflow.offer.promotion.service.AutomaticPromotionRuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(
        name = "Automatic Promotion Management",
        description = "Admin APIs for managing automatic discount promotion rules"
)
@SecurityRequirement(name = "bearerAuth")
@Validated
@RestController
@RequestMapping("/api/v1/admin/pricing/promotions")
@RequiredArgsConstructor
public class AutomaticPromotionRuleController {

    private final AutomaticPromotionRuleService promotionService;


    // CREATE AUTOMATIC PROMOTION

    @Operation(
            summary = "Create an automatic promotion",
            description = "Creates an automatic discount promotion for supported pricing modules."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Promotion created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid promotion configuration"),
            @ApiResponse(responseCode = "404", description = "Referenced resource not found"),
            @ApiResponse(responseCode = "409", description = "Promotion code already exists")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<AutomaticPromotionRuleResponse> createPromotion(
            @Valid @RequestBody AutomaticPromotionRuleRequest request
    ) {

        AutomaticPromotionRuleResponse response =
                promotionService.createPromotion(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // UPDATE AUTOMATIC PROMOTION

    @Operation(
            summary = "Update an automatic promotion",
            description = "Updates an existing automatic promotion configuration."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Promotion updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid promotion configuration"),
            @ApiResponse(responseCode = "404", description = "Promotion not found"),
            @ApiResponse(responseCode = "409", description = "Duplicate code or concurrent modification")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{promotionId}")
    public ResponseEntity<AutomaticPromotionRuleResponse> updatePromotion(
            @PathVariable @Positive Long promotionId,
            @Valid @RequestBody AutomaticPromotionRuleRequest request
    ) {

        AutomaticPromotionRuleResponse response =
                promotionService.updatePromotion(promotionId, request);

        return ResponseEntity.ok(response);
    }


    // GET PROMOTION BY ID

    @Operation(
            summary = "Get automatic promotion by ID"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Promotion retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Promotion not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{promotionId}")
    public ResponseEntity<AutomaticPromotionRuleResponse> getPromotionById(
            @PathVariable @Positive Long promotionId
    ) {

        return ResponseEntity.ok(
                promotionService.getPromotionById(promotionId)
        );
    }


    // GET ALL PROMOTIONS WITH PAGINATION

    @Operation(
            summary = "Get all automatic promotions",
            description = "Retrieves configured promotions with pagination and sorting."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<PagedModel<AutomaticPromotionRuleResponse>> getAllPromotions(

            @Parameter(description = "Pagination and sorting parameters")
            @PageableDefault(
                    size = 20,
                    sort = "priority",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        Page<AutomaticPromotionRuleResponse> response =
                promotionService.getAllPromotions(pageable);

        return ResponseEntity.ok(
                new PagedModel<>(response)
        );
    }


    // GET ACTIVE PROMOTIONS FOR A DATE

    @Operation(
            summary = "Get active automatic promotions",
            description = "Retrieves promotions that are active and effective on the specified date."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Active promotions retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid or missing date")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/active")
    public ResponseEntity<List<AutomaticPromotionRuleResponse>> getActivePromotions(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {

        return ResponseEntity.ok(
                promotionService.getActivePromotions(date)
        );
    }


    // ACTIVATE PROMOTION

    @Operation(
            summary = "Activate an automatic promotion",
            description = "Activates an existing promotion that is eligible for activation."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Promotion activated successfully"),
            @ApiResponse(responseCode = "404", description = "Promotion not found"),
            @ApiResponse(responseCode = "409", description = "Promotion is already active or cannot be activated")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{promotionId}/activate")
    public ResponseEntity<Void> activatePromotion(
            @PathVariable @Positive Long promotionId
    ) {

        promotionService.activatePromotion(promotionId);

        return ResponseEntity.noContent().build();
    }


    // DEACTIVATE PROMOTION

    @Operation(
            summary = "Deactivate an automatic promotion",
            description = "Deactivates a promotion without permanently deleting its record."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Promotion deactivated successfully"),
            @ApiResponse(responseCode = "404", description = "Promotion not found"),
            @ApiResponse(responseCode = "409", description = "Promotion is already inactive or concurrent modification occurred")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{promotionId}/deactivate")
    public ResponseEntity<Void> deactivatePromotion(
            @PathVariable @Positive Long promotionId
    ) {

        promotionService.deactivatePromotion(promotionId);

        return ResponseEntity.noContent().build();
    }
}
