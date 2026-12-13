package com.yatraflow.pricing.fee.controller;

import com.yatraflow.pricing.fee.dto.PlatformFeeRuleRequest;
import com.yatraflow.pricing.fee.dto.PlatformFeeRuleResponse;
import com.yatraflow.pricing.fee.service.PlatformFeeRuleService;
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
        name = "Platform Fee Management",
        description = "Admin APIs for managing configurable platform fee rules"
)
@SecurityRequirement(name = "bearerAuth")
@Validated
@RestController
@RequestMapping("/api/v1/admin/pricing/fee-rules")
@RequiredArgsConstructor
public class PlatformFeeRuleController {

    private final PlatformFeeRuleService platformFeeRuleService;

    // CREATE PLATFORM FEE RULE

    @Operation(
            summary = "Create a new platform fee rule",
            description = "Creates a configurable platform fee rule for the supported pricing modules."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Platform fee rule created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid fee rule configuration"),
            @ApiResponse(responseCode = "404", description = "Referenced resource not found"),
            @ApiResponse(responseCode = "409", description = "Overlapping fee rule already exists")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<PlatformFeeRuleResponse> createFeeRule(
            @Valid @RequestBody PlatformFeeRuleRequest request
    ) {

        PlatformFeeRuleResponse response =
                platformFeeRuleService.createFeeRule(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // UPDATE PLATFORM FEE RULE

    @Operation(
            summary = "Update an existing platform fee rule",
            description = "Updates the configuration of an existing platform fee rule."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Platform fee rule updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid fee rule configuration"),
            @ApiResponse(responseCode = "404", description = "Platform fee rule not found"),
            @ApiResponse(responseCode = "409", description = "Overlapping rule or concurrent modification")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{feeRuleId}")
    public ResponseEntity<PlatformFeeRuleResponse> updateFeeRule(
            @PathVariable @Positive Long feeRuleId,
            @Valid @RequestBody PlatformFeeRuleRequest request
    ) {

        PlatformFeeRuleResponse response =
                platformFeeRuleService.updateFeeRule(feeRuleId, request);

        return ResponseEntity.ok(response);
    }


    // GET PLATFORM FEE RULE BY ID

    @Operation(
            summary = "Get platform fee rule by ID"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Platform fee rule retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Platform fee rule not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{feeRuleId}")
    public ResponseEntity<PlatformFeeRuleResponse> getFeeRuleById(
            @PathVariable @Positive Long feeRuleId
    ) {

        return ResponseEntity.ok(
                platformFeeRuleService.getFeeRuleById(feeRuleId)
        );
    }


    // GET ALL PLATFORM FEE RULES WITH PAGINATION

    @Operation(
            summary = "Get all platform fee rules",
            description = "Retrieves all configured platform fee rules with pagination and sorting."
    )
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<PagedModel<PlatformFeeRuleResponse>> getAllFeeRules(

            @Parameter(description = "Pagination and sorting parameters")
            @PageableDefault(
                    size = 20,
                    sort = "priority",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        Page<PlatformFeeRuleResponse> response =
                platformFeeRuleService.getAllFeeRules(pageable);

        return ResponseEntity.ok(
                new PagedModel<>(response)
        );
    }


    // GET ACTIVE PLATFORM FEE RULES FOR A DATE

    @Operation(
            summary = "Get active platform fee rules",
            description = "Retrieves all active platform fee rules applicable on the specified date."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Active platform fee rules retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid or missing date")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/active")
    public ResponseEntity<List<PlatformFeeRuleResponse>> getActiveFeeRules(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {

        return ResponseEntity.ok(
                platformFeeRuleService.getActiveFeeRules(date)
        );
    }


    // DEACTIVATE PLATFORM FEE RULE

    @Operation(
            summary = "Deactivate a platform fee rule",
            description = "Deactivates a platform fee rule without permanently deleting it."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Platform fee rule deactivated successfully"),
            @ApiResponse(responseCode = "404", description = "Platform fee rule not found"),
            @ApiResponse(responseCode = "409", description = "Rule is already inactive or concurrent modification occurred")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{feeRuleId}/deactivate")
    public ResponseEntity<Void> deactivateFeeRule(
            @PathVariable @Positive Long feeRuleId
    ) {

        platformFeeRuleService.deactivateFeeRule(feeRuleId);

        return ResponseEntity.noContent().build();
    }
}
