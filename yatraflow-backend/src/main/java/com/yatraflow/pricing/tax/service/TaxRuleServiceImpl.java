package com.yatraflow.pricing.tax.service;

import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceAlreadyExistsException;
import com.yatraflow.exception.ResourceNotFoundException;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.tax.dto.TaxRuleRequest;
import com.yatraflow.pricing.tax.dto.TaxRuleResponse;
import com.yatraflow.pricing.tax.entity.TaxRule;
import com.yatraflow.pricing.tax.mapper.TaxRuleMapper;
import com.yatraflow.pricing.tax.repository.TaxRuleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import java.util.ArrayList;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class TaxRuleServiceImpl implements TaxRuleService {

    private final TaxRuleRepository taxRuleRepository;
    private final HotelRepository hotelRepository;
    private final HotelRoomTypeRepository roomTypeRepository;
    private final TaxRuleMapper taxRuleMapper;


    // CREATE TAX RULE

    @Override
    @Transactional
    @CacheEvict(value = "activeTaxRules", allEntries = true)
    public TaxRuleResponse createTaxRule(TaxRuleRequest request) {

        validateRequest(request);
        validateScopeConfiguration(request);

        String taxCode = normalizeTaxCode(request.getTaxCode());

        if (Boolean.TRUE.equals(request.getActive())) {
            validateNoOverlappingRule(request, taxCode, null);
        }

        TaxRule taxRule = taxRuleMapper.toEntity(request);

        taxRule.setName(request.getName().trim());
        taxRule.setTaxCode(taxCode);

        TaxRule savedRule = taxRuleRepository.save(taxRule);

        log.info(
                "Tax rule created. id={}, taxCode={}, scope={}",
                savedRule.getId(),
                savedRule.getTaxCode(),
                savedRule.getScope()
        );

        return taxRuleMapper.toResponse(savedRule);
    }


    // UPDATE TAX RULE

    @Override
    @Transactional
    @CacheEvict(value = "activeTaxRules", allEntries = true)
    public TaxRuleResponse updateTaxRule(
            Long taxRuleId,
            TaxRuleRequest request
    ) {

        TaxRule existingRule = taxRuleRepository.findById(taxRuleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tax rule not found with ID: " + taxRuleId
                ));

        validateRequest(request);
        validateScopeConfiguration(request);

        String taxCode = normalizeTaxCode(request.getTaxCode());

        if (Boolean.TRUE.equals(request.getActive())) {
            validateNoOverlappingRule(request, taxCode, taxRuleId);
        }

        try {

            taxRuleMapper.updateEntityFromRequest(request, existingRule);

            existingRule.setName(request.getName().trim());
            existingRule.setTaxCode(taxCode);

            TaxRule updatedRule =
                    taxRuleRepository.saveAndFlush(existingRule);

            log.info(
                    "Tax rule updated. id={}, taxCode={}",
                    updatedRule.getId(),
                    updatedRule.getTaxCode()
            );

            return taxRuleMapper.toResponse(updatedRule);

        } catch (OptimisticLockingFailureException exception) {

            log.warn(
                    "Concurrent tax rule update detected. id={}",
                    taxRuleId
            );

            throw new BusinessException(
                    "This tax rule was modified by another administrator. "
                            + "Please refresh and try again.",
                    exception
            );
        }
    }


    // GET TAX RULE BY ID

    @Override
    public TaxRuleResponse getTaxRuleById(Long taxRuleId) {

        TaxRule taxRule = taxRuleRepository.findById(taxRuleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tax rule not found with ID: " + taxRuleId
                ));

        return taxRuleMapper.toResponse(taxRule);
    }


    // GET ALL TAX RULES WITH PAGINATION

    @Override
    public Page<TaxRuleResponse> getAllTaxRules(Pageable pageable) {

        return taxRuleRepository.findAll(pageable)
                .map(taxRuleMapper::toResponse);
    }


    // GET ACTIVE TAX RULES WITH REDIS CACHING

    @Override
    @Cacheable(
            value = "activeTaxRules",
            key = "#date.toString"
    )
    public List<TaxRuleResponse> getActiveTaxRules(LocalDate date) {

        if (date == null) {
            throw new BusinessException(
                    "Date is required to fetch active tax rules."
            );
        }

        log.debug(
                "Fetching active tax rules from database. date={}",
                date
        );

        List<TaxRuleResponse> rules = taxRuleRepository
                .findActiveRulesForDate(date)
                .stream()
                .map(taxRuleMapper::toResponse)
                .collect(Collectors.toCollection(ArrayList::new));

        log.debug(
                "Active tax rules fetched. date={}, count={}",
                date,
                rules.size()
        );

        return rules;
    }


    // DEACTIVATE TAX RULE

    @Override
    @Transactional
    @CacheEvict(value = "activeTaxRules", allEntries = true)
    public void deactivateTaxRule(Long taxRuleId) {

        TaxRule taxRule = taxRuleRepository.findById(taxRuleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tax rule not found with ID: " + taxRuleId
                ));

        if (Boolean.FALSE.equals(taxRule.getActive())) {
            throw new BusinessException(
                    "Tax rule is already inactive."
            );
        }

        taxRule.setActive(false);

        taxRuleRepository.save(taxRule);

        log.info(
                "Tax rule deactivated. id={}, taxCode={}",
                taxRuleId,
                taxRule.getTaxCode()
        );
    }


    // REQUEST VALIDATION

    private void validateRequest(TaxRuleRequest request) {

        if (request == null) {
            throw new BusinessException(
                    "Tax rule request cannot be null."
            );
        }

        if (request.getName() == null || request.getName().isBlank()) {
            throw new BusinessException(
                    "Tax rule name is required."
            );
        }

        if (request.getTaxCode() == null
                || request.getTaxCode().isBlank()) {

            throw new BusinessException(
                    "Tax code is required."
            );
        }

        if (request.getEffectiveFrom() == null) {
            throw new BusinessException(
                    "Effective start date is required."
            );
        }

        if (request.getEffectiveTo() != null
                && request.getEffectiveTo()
                .isBefore(request.getEffectiveFrom())) {

            throw new BusinessException(
                    "Effective end date cannot be before start date."
            );
        }

        if (request.getScope() == null) {
            throw new BusinessException(
                    "Pricing scope is required."
            );
        }

        if (request.getRate() == null
                || request.getRate().compareTo(BigDecimal.ZERO) < 0
                || request.getRate().compareTo(
                new BigDecimal("100.00")
        ) > 0) {

            throw new BusinessException(
                    "Tax rate must be between 0 and 100."
            );
        }

        if (request.getTreatment() == null) {
            throw new BusinessException(
                    "Tax treatment is required."
            );
        }

        if (request.getActive() == null) {
            throw new BusinessException(
                    "Active status is required."
            );
        }

        if (request.getPriority() == null) {
            throw new BusinessException(
                    "Priority is required."
            );
        }
    }


    // SCOPE VALIDATION

    private void validateScopeConfiguration(TaxRuleRequest request) {

        PricingScope scope = request.getScope();
        PricingModule module = request.getModule();

        Long parentReferenceId = request.getParentReferenceId();
        Long scopeReferenceId = request.getScopeReferenceId();

        switch (scope) {

            case GLOBAL -> {

                if (module != null
                        || parentReferenceId != null
                        || scopeReferenceId != null) {

                    throw new BusinessException(
                            "GLOBAL scope cannot contain module or reference IDs."
                    );
                }
            }

            case MODULE -> {

                if (module == null
                        || parentReferenceId != null
                        || scopeReferenceId != null) {

                    throw new BusinessException(
                            "MODULE scope requires a module and no reference IDs."
                    );
                }
            }

            case HOTEL -> {

                if (module != PricingModule.HOTEL
                        || parentReferenceId != null
                        || scopeReferenceId == null
                        || scopeReferenceId <= 0) {

                    throw new BusinessException(
                            "HOTEL scope requires HOTEL module and a valid hotel ID."
                    );
                }

                if (!hotelRepository.existsById(scopeReferenceId)) {
                    throw new ResourceNotFoundException(
                            "Hotel not found with ID: " + scopeReferenceId
                    );
                }
            }

            case ROOM_TYPE -> {

                if (module != PricingModule.HOTEL
                        || parentReferenceId == null
                        || parentReferenceId <= 0
                        || scopeReferenceId == null
                        || scopeReferenceId <= 0) {

                    throw new BusinessException(
                            "ROOM_TYPE scope requires HOTEL module, hotel ID "
                                    + "and room type ID."
                    );
                }

                if (!hotelRepository.existsById(parentReferenceId)) {
                    throw new ResourceNotFoundException(
                            "Hotel not found with ID: " + parentReferenceId
                    );
                }

                if (roomTypeRepository.findByIdAndHotelId(
                        scopeReferenceId,
                        parentReferenceId
                ).isEmpty()) {

                    throw new ResourceNotFoundException(
                            "Room type does not belong to the specified hotel."
                    );
                }
            }

            case FLIGHT_ROUTE,
                 FLIGHT_CLASS,
                 TRAIN_ROUTE,
                 TRAIN_CLASS,
                 TRAIN_QUOTA,
                 BUS_ROUTE,
                 BUS_OPERATOR,
                 BUS_SEAT_TYPE,
                 CAB_CATEGORY,
                 CAB_VEHICLE_TYPE -> {

                PricingModule expectedModule = getExpectedModule(scope);

                if (module != expectedModule
                        || scopeReferenceId == null
                        || scopeReferenceId <= 0
                        || (parentReferenceId != null
                        && parentReferenceId <= 0)) {

                    throw new BusinessException(
                            "Invalid module or reference configuration for scope: "
                                    + scope
                    );
                }
            }
        }
    }


    // DETERMINE EXPECTED MODULE

    private PricingModule getExpectedModule(PricingScope scope) {

        return switch (scope) {

            case FLIGHT_ROUTE, FLIGHT_CLASS ->
                    PricingModule.FLIGHT;

            case TRAIN_ROUTE, TRAIN_CLASS, TRAIN_QUOTA ->
                    PricingModule.TRAIN;

            case BUS_ROUTE, BUS_OPERATOR, BUS_SEAT_TYPE ->
                    PricingModule.BUS;

            case CAB_CATEGORY, CAB_VEHICLE_TYPE ->
                    PricingModule.CAB;

            default -> throw new BusinessException(
                    "Unsupported pricing scope: " + scope
            );
        };
    }


    // OVERLAPPING RULE VALIDATION

    private void validateNoOverlappingRule(
            TaxRuleRequest request,
            String taxCode,
            Long excludeId
    ) {

        boolean overlapping = taxRuleRepository.existsOverlappingRule(
                taxCode,
                request.getScope(),
                request.getModule(),
                request.getParentReferenceId(),
                request.getScopeReferenceId(),
                request.getEffectiveFrom(),
                request.getEffectiveTo(),
                excludeId
        );

        if (overlapping) {
            throw new ResourceAlreadyExistsException(
                    "An active tax rule with the same tax code and scope "
                            + "already exists for an overlapping effective period."
            );
        }
    }


    // TAX CODE NORMALIZATION

    private String normalizeTaxCode(String taxCode) {

        if (taxCode == null || taxCode.isBlank()) {
            throw new BusinessException(
                    "Tax code is required."
            );
        }

        return taxCode.trim().toUpperCase(Locale.ROOT);
    }
}