
package com.yatraflow.pricing.tax.controller;

import com.yatraflow.pricing.tax.dto.TaxRuleRequest;
import com.yatraflow.pricing.tax.dto.TaxRuleResponse;
import com.yatraflow.pricing.tax.service.TaxRuleService;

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
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(
        name = "Tax Rule Management",
        description = "Admin APIs for managing configurable tax rules"
)
@SecurityRequirement(name = "bearerAuth")
@Validated
@RestController
@RequestMapping("/api/v1/admin/pricing/tax-rules")
@RequiredArgsConstructor
public class TaxRuleController {

    private final TaxRuleService taxRuleService;


    // CREATE TAX RULE

    @Operation(summary = "Create a new tax rule")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Tax rule created"),
            @ApiResponse(responseCode = "400", description = "Invalid tax rule configuration"),
            @ApiResponse(responseCode = "404", description = "Referenced resource not found"),
            @ApiResponse(responseCode = "409", description = "Overlapping tax rule exists")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<TaxRuleResponse> createTaxRule(
            @Valid @RequestBody TaxRuleRequest request
    ) {

        TaxRuleResponse response = taxRuleService.createTaxRule(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // UPDATE TAX RULE

    @Operation(summary = "Update an existing tax rule")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tax rule updated"),
            @ApiResponse(responseCode = "404", description = "Tax rule not found"),
            @ApiResponse(responseCode = "409", description = "Overlapping rule or concurrent modification")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{taxRuleId}")
    public ResponseEntity<TaxRuleResponse> updateTaxRule(
            @PathVariable @Positive Long taxRuleId,
            @Valid @RequestBody TaxRuleRequest request
    ) {

        TaxRuleResponse response =
                taxRuleService.updateTaxRule(taxRuleId, request);

        return ResponseEntity.ok(response);
    }


    // GET TAX RULE BY ID

    @Operation(summary = "Get tax rule by ID")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{taxRuleId}")
    public ResponseEntity<TaxRuleResponse> getTaxRuleById(
            @PathVariable @Positive Long taxRuleId
    ) {

        return ResponseEntity.ok(
                taxRuleService.getTaxRuleById(taxRuleId)
        );
    }


    // GET ALL TAX RULES WITH PAGINATION

    @Operation(summary = "Get all tax rules with pagination")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<PagedModel<TaxRuleResponse>> getAllTaxRules(
            @Parameter(description = "Pagination and sorting parameters")
            @PageableDefault(
                    size = 20,
                    sort = "priority",
                    direction = org.springframework.data.domain.Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        Page<TaxRuleResponse> response =
                taxRuleService.getAllTaxRules(pageable);

        return ResponseEntity.ok(
                new PagedModel<>(response)
        );
    }


    // GET ACTIVE TAX RULES FOR A DATE

    @Operation(summary = "Get active tax rules for a specific date")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/active")
    public ResponseEntity<List<TaxRuleResponse>> getActiveTaxRules(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {

        return ResponseEntity.ok(
                taxRuleService.getActiveTaxRules(date)
        );
    }


    // DEACTIVATE TAX RULE

    @Operation(summary = "Deactivate an existing tax rule")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tax rule deactivated"),
            @ApiResponse(responseCode = "404", description = "Tax rule not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{taxRuleId}/deactivate")
    public ResponseEntity<Void> deactivateTaxRule(
            @PathVariable @Positive Long taxRuleId
    ) {

        taxRuleService.deactivateTaxRule(taxRuleId);

        return ResponseEntity.noContent().build();
    }
}
