
package com.yatraflow.pricing.tax.entity;

import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.tax.enums.TaxTreatment;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "tax_rules",
        indexes = {
                @Index(
                        name = "idx_tax_rule_scope_module",
                        columnList = "scope, module"
                ),
                @Index(
                        name = "idx_tax_rule_parent_reference",
                        columnList = "parent_reference_id"
                ),
                @Index(
                        name = "idx_tax_rule_scope_reference",
                        columnList = "scope_reference_id"
                ),
                @Index(
                        name = "idx_tax_rule_active_dates",
                        columnList = "active, effective_from, effective_to"
                ),
                @Index(
                        name = "idx_tax_rule_code",
                        columnList = "tax_code"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    @NotBlank
    @Size(max = 50)
    @Column(name = "tax_code", nullable = false, length = 50)
    private String taxCode;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PricingScope scope;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PricingModule module;

    @Column(name = "parent_reference_id")
    private Long parentReferenceId;

    @Column(name = "scope_reference_id")
    private Long scopeReferenceId;

    @NotNull
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal rate;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaxTreatment treatment;

    @NotNull
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @NotNull
    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    @NotNull
    @Builder.Default
    @Column(nullable = false)
    private Integer priority = 0;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    @NotNull
    @Builder.Default
    @Column(
            name = "applies_to_fees",
            nullable = false,
            columnDefinition = "boolean not null default false"
    )
    private Boolean appliesToFees = false;
}
