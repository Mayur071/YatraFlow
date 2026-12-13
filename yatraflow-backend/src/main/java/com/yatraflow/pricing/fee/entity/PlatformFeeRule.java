package com.yatraflow.pricing.fee.entity;


import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.fee.enums.FeeType;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;


@Entity
@Table(

        name = "platform_fee_rules",
        indexes = {

                @Index(
                        name = "idx_platform_fee_scope_module",
                        columnList = "scope, module"
                ),
                @Index(
                        name = "idx_platform_fee_parent_reference",
                        columnList = "parent_reference_id"
                ),
                @Index(
                        name = "idx_platform_fee_scope_reference",
                        columnList = "scope_reference_id"
                ),
                @Index(
                        name = "idx_platform_fee_active_dates",
                        columnList = "active, effective_from, effective_to"
                ),
                @Index(
                        name = "idx_platform_fee_code",
                        columnList = "fee_code"
                )

        }
)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class PlatformFeeRule {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    @NotBlank
    @Size(max = 50)
    @Column(name = "fee_code", nullable = false, length = 50)
    private String feeCode;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "fee_type", nullable = false, length = 20)
    private FeeType feeType;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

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
}
