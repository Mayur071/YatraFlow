package com.yatraflow.pricing.fee.service;

import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceAlreadyExistsException;
import com.yatraflow.exception.ResourceNotFoundException;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.fee.dto.PlatformFeeRuleRequest;
import com.yatraflow.pricing.fee.dto.PlatformFeeRuleResponse;
import com.yatraflow.pricing.fee.entity.PlatformFeeRule;
import com.yatraflow.pricing.fee.enums.FeeType;
import com.yatraflow.pricing.fee.mapper.PlatformFeeRuleMapper;
import com.yatraflow.pricing.fee.repositoy.PlatformFeeRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.security.Key;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class PlatformFeeRuleServiceImpl implements PlatformFeeRuleService{


    private static final String ACTIVE_FEE_RULES_CACHE = "activePlatformFeeRules";

    /*
     * PostgreSQL advisory-lock namespace reserved for platform fee rules.
     * Keep this value unique across the application.
     */

    private static final int FEE_RULE_LOCK_NAMESPACE = 731204;

    private static final BigDecimal MAX_PERCENTAGE = new BigDecimal("100");

    private final PlatformFeeRuleRepository feeRuleRepository;

    private final HotelRepository hotelRepository;

    private final HotelRoomTypeRepository roomTypeRepository;

    private final PlatformFeeRuleMapper feeRuleMapper;

    private final CacheManager cacheManager;

    private final JdbcTemplate jdbcTemplate;



    // CREATE FEE RULE
    @Override
    @Transactional
    public PlatformFeeRuleResponse createFeeRule(PlatformFeeRuleRequest request) {

        validateRequest(request);
        validateScopeConfiguration(request);

        String feeCode = normalizeFeeCode(request.getFeeCode());

        if(Boolean.TRUE.equals(request.getActive())) {
            acquireConfigurationLock(request, feeCode);

            validateNoOverlappingRule(request,feeCode,null);
        }

        PlatformFeeRule feeRule = feeRuleMapper.toEntity(request);

        feeRule.setName(request.getName().trim());
        feeRule.setFeeCode(feeCode);

        try{
            PlatformFeeRule savedRule = feeRuleRepository.saveAndFlush(feeRule);

            evictActiveFeeRulesAfterCommit();

            log.info(
                    "Platform fee rule created. id={}, feeCode={}, scope={}",
                    savedRule.getId(),
                    savedRule.getFeeCode(),
                    savedRule.getScope()
            );
            return feeRuleMapper.toResponse(savedRule);

        } catch (OptimisticLockingFailureException exception){

            log.warn("Optimistic locking conflict while creating platform fee rule. feeCode={}", feeCode);

            throw new BusinessException(
                    "The platform fee rule could not be created due to a concurrent modification. "
                            + "Please retry.",
                    exception
            );
        }
    }


    // UPDATE FEE RULE
    @Override
    public PlatformFeeRuleResponse updateFeeRule(Long feeRuleId, PlatformFeeRuleRequest request) {

        validateId(feeRuleId);

        PlatformFeeRule existingRule = feeRuleRepository.findById(feeRuleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Platform fee rule not found with ID: " + feeRuleId
                ));

        validateRequest(request);
        validateScopeConfiguration(request);

        String feeCode = normalizeFeeCode(request.getFeeCode());

        if (Boolean.TRUE.equals(request.getActive())) {

            acquireConfigurationLock(request, feeCode);

            validateNoOverlappingRule(
                    request,
                    feeCode,
                    feeRuleId
            );
        }

        try {

            feeRuleMapper.updateEntityFromRequest(
                    request,
                    existingRule
            );

            existingRule.setName(request.getName().trim());
            existingRule.setFeeCode(feeCode);

            PlatformFeeRule updatedRule =
                    feeRuleRepository.saveAndFlush(existingRule);

            evictActiveFeeRulesAfterCommit();

            log.info(
                    "Platform fee rule updated. id={}, feeCode={}, version={}",
                    updatedRule.getId(),
                    updatedRule.getFeeCode(),
                    updatedRule.getVersion()
            );

            return feeRuleMapper.toResponse(updatedRule);

        } catch (OptimisticLockingFailureException exception) {

            log.warn(
                    "Concurrent platform fee rule update detected. id={}",
                    feeRuleId
            );

            throw new BusinessException(
                    "This platform fee rule was modified by another administrator. "
                            + "Please refresh and try again.",
                    exception
            );
        }
    }


    // GET FEE RULE BY ID

    @Override
    public PlatformFeeRuleResponse getFeeRuleById(Long feeRuleId) {

        validateId(feeRuleId);

        PlatformFeeRule feeRule = feeRuleRepository.findById(feeRuleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Platform fee rule not found with ID: " + feeRuleId
                ));

        return feeRuleMapper.toResponse(feeRule);
    }



    // GET ALL FEE RULES WITH PAGINATION
    @Override
    public Page<PlatformFeeRuleResponse> getAllFeeRules(Pageable pageable) {

        if(pageable == null){
            throw new BusinessException("Pagination is required.");
        }

        return feeRuleRepository.findAll(pageable).map(feeRuleMapper::toResponse);
    }


    // GET ACTIVE FEE RULES WITH REDIS CACHING
    @Override
    @Cacheable(
            value = ACTIVE_FEE_RULES_CACHE,
            key = "#date.toString()",
            condition = "#date != null"
    )
    public List<PlatformFeeRuleResponse> getActiveFeeRules(LocalDate date) {

        if(date == null){
            throw new BusinessException("Date is required to fetch active platform fee rules.");
        }

        log.debug("Fetching active platform fee rules from database.date={}", date);

        List<PlatformFeeRuleResponse> rules = feeRuleRepository.findActiveRulesForDate(date)
                .stream()
                .map(feeRuleMapper::toResponse)
                .toList();

        log.debug("Active platform fee rules fetched. date={}, count={}",date,rules.size());

        return rules;

    }

    @Override
    public void deactivateFeeRule(Long feeRuleId) {

        validateId(feeRuleId);

        PlatformFeeRule feeRule = feeRuleRepository.findById(feeRuleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Platform fee rule not found with ID: " + feeRuleId
                ));

        if (Boolean.FALSE.equals(feeRule.getActive())) {
            throw new BusinessException(
                    "Platform fee rule is already inactive."
            );
        }

        try {

            feeRule.setActive(false);

            feeRuleRepository.saveAndFlush(feeRule);

            evictActiveFeeRulesAfterCommit();

            log.info(
                    "Platform fee rule deactivated. id={}, feeCode={}",
                    feeRule.getId(),
                    feeRule.getFeeCode()
            );

        } catch (OptimisticLockingFailureException exception) {

            log.warn(
                    "Concurrent platform fee rule deactivation detected. id={}",
                    feeRuleId
            );

            throw new BusinessException(
                    "This platform fee rule was modified by another administrator. "
                            + "Please refresh and try again.",
                    exception
            );
        }
    }



    // REQUEST VALIDATION

    private void validateRequest(PlatformFeeRuleRequest request){

        if(request == null){
            throw new BusinessException("Platform fee rule cannot be null.");
        }

        if(request.getName() == null || request.getName().isBlank()){
            throw new BusinessException("Platform fee name is required");
        }

        if(request.getFeeCode() == null || request.getFeeCode().isBlank()){
            throw new BusinessException("Fee code is required");
        }

        if(request.getFeeType() == null){
            throw  new BusinessException("Fee type is required");
        }

        if(request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0){
            throw new BusinessException("Fee amount must be greater than zero");
        }

        if (request.getFeeType() == FeeType.PERCENTAGE
                && request.getAmount().compareTo(MAX_PERCENTAGE) > 0) {
            throw new BusinessException(
                    "Percentage fee cannot exceed 100%."
            );
        }

        if (request.getScope() == null) {
            throw new BusinessException(
                    "Pricing scope is required."
            );
        }

        if (request.getEffectiveFrom() == null) {
            throw new BusinessException(
                    "Effective start date is required."
            );
        }

        if (request.getEffectiveFrom().isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Effective start date cannot be in the past."
            );
        }

        if (request.getEffectiveTo() != null
                && request.getEffectiveTo()
                .isBefore(request.getEffectiveFrom())) {
            throw new BusinessException(
                    "Effective end date cannot be before start date."
            );
        }

        if (request.getActive() == null) {
            throw new BusinessException(
                    "Active status is required."
            );
        }

        if (request.getPriority() == null || request.getPriority() < 0) {
            throw new BusinessException(
                    "Priority cannot be negative."
            );
        }

        if (request.getParentReferenceId() != null
                && request.getParentReferenceId() <= 0) {
            throw new BusinessException(
                    "Parent reference ID must be positive."
            );
        }

        if (request.getScopeReferenceId() != null
                && request.getScopeReferenceId() <= 0) {
            throw new BusinessException(
                    "Scope reference ID must be positive."
            );
        }

        validateSupportModule(request.getModule());
    }

    // SUPPORTED MODULE VALIDATION

    private void validateSupportModule(PricingModule module){

        if (module == null){
            return;
        }

    }

    // SCOPE CONFIGURATION VALIDATION

    private void validateScopeConfiguration(
            PlatformFeeRuleRequest request
    ) {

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
                        || scopeReferenceId == null) {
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
                        || scopeReferenceId == null) {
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

            case FLIGHT_ROUTE, FLIGHT_CLASS -> {

                validateModuleReferenceScope(
                        module,
                        PricingModule.FLIGHT,
                        parentReferenceId,
                        scopeReferenceId,
                        scope
                );
            }

            case TRAIN_ROUTE, TRAIN_CLASS, TRAIN_QUOTA -> {

                validateModuleReferenceScope(
                        module,
                        PricingModule.TRAIN,
                        parentReferenceId,
                        scopeReferenceId,
                        scope
                );
            }

            case BUS_ROUTE, BUS_OPERATOR, BUS_SEAT_TYPE,
                 CAB_CATEGORY, CAB_VEHICLE_TYPE -> {

                throw new BusinessException(
                        "This pricing scope is outside the current YatraFlow scope: "
                                + scope
                );
            }
        }
    }


    private void validateModuleReferenceScope(
            PricingModule actualModule,
            PricingModule expectedModule,
            Long parentReferenceId,
            Long scopeReferenceId,
            PricingScope scope
    ) {

        if (actualModule != expectedModule
                || scopeReferenceId == null) {
            throw new BusinessException(
                    "Invalid module or reference configuration for scope: " + scope
            );
        }

        // Validate positive IDs as well as the module/scope combination.
        if (scopeReferenceId <= 0
                || (parentReferenceId != null && parentReferenceId <= 0)) {
            throw new BusinessException(
                    "Reference IDs must be positive for scope: " + scope
            );
        }
    }


    // OVERLAPPING RULE VALIDATION

    private void validateNoOverlappingRule(
            PlatformFeeRuleRequest request,
            String feeCode,
            Long excludeId
    ) {

        boolean overlapping = feeRuleRepository.existsOverlappingRule(
                feeCode,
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
                    "An active platform fee rule with the same fee code and scope "
                            + "already exists for an overlapping effective period."
            );
        }
    }


    // DATABASE-LEVEL CONCURRENCY CONTROL

    private void acquireConfigurationLock(
            PlatformFeeRuleRequest request,
            String normalizedFeeCode
    ) {

        /*
         * All transactions modifying the same fee-rule configuration
         * acquire the same PostgreSQL transaction-scoped advisory lock.
         *
         * Hash collisions can only cause additional serialization;
         * they cannot allow overlapping rules through.
         */
        String lockIdentity = String.join(
                "|",
                normalizedFeeCode,
                request.getScope().name(),
                Objects.toString(request.getModule(), "NULL"),
                Objects.toString(request.getParentReferenceId(), "NULL"),
                Objects.toString(request.getScopeReferenceId(), "NULL")
        );

        int lockKey = lockIdentity.hashCode();

        try {

            jdbcTemplate.execute(
                    (ConnectionCallback<Void>) connection -> {

                        try (PreparedStatement statement =
                                     connection.prepareStatement(
                                             "SELECT pg_advisory_xact_lock(?, ?)"
                                     )) {

                            statement.setInt(1, FEE_RULE_LOCK_NAMESPACE);
                            statement.setInt(2, lockKey);
                            statement.execute();
                        }

                        return null;
                    }
            );

        } catch (DataAccessException exception) {

            log.error(
                    "Unable to acquire platform fee configuration lock. feeCode={}",
                    normalizedFeeCode,
                    exception
            );

            throw new BusinessException(
                    "Unable to process this platform fee rule right now. Please retry.",
                    exception
            );
        }
    }


    // FEE CODE NORMALIZATION

    private String normalizeFeeCode(String feeCode) {

        if (feeCode == null || feeCode.isBlank()) {
            throw new BusinessException(
                    "Fee code is required."
            );
        }

        return feeCode.trim().toUpperCase(Locale.ROOT);
    }


    // ID VALIDATION

    private void validateId(Long feeRuleId) {

        if (feeRuleId == null || feeRuleId <= 0) {
            throw new BusinessException(
                    "Invalid platform fee rule ID."
            );
        }
    }


    // CACHE INVALIDATION AFTER TRANSACTION COMMIT

    private void evictActiveFeeRulesAfterCommit() {

        Runnable evictionTask = () -> {

            Cache cache = cacheManager.getCache(
                    ACTIVE_FEE_RULES_CACHE
            );

            if (cache != null) {
                cache.clear();

                log.debug(
                        "Active platform fee rules cache cleared after transaction commit."
                );
            } else {
                log.error(
                        "Cache '{}' is not configured.",
                        ACTIVE_FEE_RULES_CACHE
                );
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {
                            evictionTask.run();
                        }
                    }
            );

        } else {
            evictionTask.run();
        }
    }
}
