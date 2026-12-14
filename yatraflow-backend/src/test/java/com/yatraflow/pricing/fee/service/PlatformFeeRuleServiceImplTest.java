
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
import com.yatraflow.pricing.fee.repository.PlatformFeeRuleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlatformFeeRuleServiceImplTest {

    @Mock
    private PlatformFeeRuleRepository feeRuleRepository;

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private HotelRoomTypeRepository roomTypeRepository;

    @Mock
    private PlatformFeeRuleMapper feeRuleMapper;

    @Mock
    private CacheManager cacheManager;

    @Mock
    private Cache activeFeeRulesCache;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private PlatformFeeRuleServiceImpl platformFeeRuleService;

    private PlatformFeeRuleRequest request;
    private PlatformFeeRule feeRule;
    private PlatformFeeRuleResponse response;

    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {

        request = PlatformFeeRuleRequest.builder()
                .name("Hotel Convenience Fee")
                .feeCode("HOTEL_CONVENIENCE")
                .feeType(FeeType.FIXED)
                .amount(new BigDecimal("50.00"))
                .scope(PricingScope.GLOBAL)
                .effectiveFrom(today)
                .effectiveTo(null)
                .active(true)
                .priority(1)
                .build();

        feeRule = PlatformFeeRule.builder()
                .id(1L)
                .name("Hotel Convenience Fee")
                .feeCode("HOTEL_CONVENIENCE")
                .feeType(FeeType.FIXED)
                .amount(new BigDecimal("50.00"))
                .scope(PricingScope.GLOBAL)
                .effectiveFrom(today)
                .effectiveTo(null)
                .active(true)
                .priority(1)
                .build();

        response = mock(PlatformFeeRuleResponse.class);
    }

    private void mockCacheEviction() {
        when(cacheManager.getCache("activePlatformFeeRules"))
                .thenReturn(activeFeeRulesCache);
    }

    private void mockAdvisoryLock() {
        // JdbcTemplate is mocked; execute() will not execute the callback.
    }

    private void mockNoOverlappingRule() {

        when(feeRuleRepository.existsOverlappingRule(
                anyString(),
                any(PricingScope.class),
                nullable(PricingModule.class),
                nullable(Long.class),
                nullable(Long.class),
                any(LocalDate.class),
                nullable(LocalDate.class),
                nullable(Long.class)
        )).thenReturn(false);
    }


    // CREATE TESTS

    @Test
    void createFeeRule_shouldCreateSuccessfully() {

        mockCacheEviction();
        mockNoOverlappingRule();

        when(feeRuleMapper.toEntity(request)).thenReturn(feeRule);
        when(feeRuleRepository.saveAndFlush(any(PlatformFeeRule.class)))
                .thenReturn(feeRule);
        when(feeRuleMapper.toResponse(feeRule)).thenReturn(response);

        PlatformFeeRuleResponse result =
                platformFeeRuleService.createFeeRule(request);

        assertNotNull(result);

        verify(feeRuleMapper).toEntity(request);
        verify(feeRuleRepository).saveAndFlush(any(PlatformFeeRule.class));
        verify(feeRuleMapper).toResponse(feeRule);
        verify(activeFeeRulesCache).clear();
    }

    @Test
    void createFeeRule_shouldRejectNullRequest() {

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(null)
        );

        verifyNoInteractions(feeRuleRepository);
    }

    @Test
    void createFeeRule_shouldRejectZeroAmount() {

        request.setAmount(BigDecimal.ZERO);

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createFeeRule_shouldRejectNegativeAmount() {

        request.setAmount(new BigDecimal("-10"));

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createFeeRule_shouldRejectPercentageAbove100() {

        request.setFeeType(FeeType.PERCENTAGE);
        request.setAmount(new BigDecimal("101"));

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createFeeRule_shouldAcceptPercentageOf100() {

        request.setFeeType(FeeType.PERCENTAGE);
        request.setAmount(new BigDecimal("100"));

        mockCacheEviction();
        mockNoOverlappingRule();

        when(feeRuleMapper.toEntity(request)).thenReturn(feeRule);
        when(feeRuleRepository.saveAndFlush(any(PlatformFeeRule.class)))
                .thenReturn(feeRule);
        when(feeRuleMapper.toResponse(feeRule)).thenReturn(response);

        assertNotNull(platformFeeRuleService.createFeeRule(request));
    }

    @Test
    void createFeeRule_shouldRejectInvalidEffectiveDateRange() {

        request.setEffectiveFrom(today.plusDays(5));
        request.setEffectiveTo(today);

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createFeeRule_shouldRejectPastEffectiveFromDate() {

        request.setEffectiveFrom(today.minusDays(1));

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createFeeRule_shouldRejectOverlappingActiveRule() {

        when(feeRuleRepository.existsOverlappingRule(
                eq("HOTEL_CONVENIENCE"),
                eq(PricingScope.GLOBAL),
                isNull(),
                isNull(),
                isNull(),
                eq(today),
                isNull(),
                isNull()
        )).thenReturn(true);

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createFeeRule_shouldSkipOverlapCheckForInactiveRule() {

        request.setActive(false);

        mockCacheEviction();

        when(feeRuleMapper.toEntity(request)).thenReturn(feeRule);
        when(feeRuleRepository.saveAndFlush(any(PlatformFeeRule.class)))
                .thenReturn(feeRule);
        when(feeRuleMapper.toResponse(feeRule)).thenReturn(response);

        assertNotNull(platformFeeRuleService.createFeeRule(request));

        verify(feeRuleRepository, never()).existsOverlappingRule(
                anyString(),
                any(PricingScope.class),
                nullable(PricingModule.class),
                nullable(Long.class),
                nullable(Long.class),
                any(LocalDate.class),
                nullable(LocalDate.class),
                nullable(Long.class)
        );
    }

    @Test
    void createFeeRule_shouldNormalizeFeeCodeAndName() {

        mockCacheEviction();
        mockNoOverlappingRule();

        request.setName("  Hotel Convenience Fee  ");
        request.setFeeCode(" hotel_convenience ");

        when(feeRuleMapper.toEntity(request)).thenReturn(feeRule);
        when(feeRuleRepository.saveAndFlush(any(PlatformFeeRule.class)))
                .thenReturn(feeRule);
        when(feeRuleMapper.toResponse(feeRule)).thenReturn(response);

        platformFeeRuleService.createFeeRule(request);

        verify(feeRuleRepository).saveAndFlush(argThat(rule ->
                "HOTEL_CONVENIENCE".equals(rule.getFeeCode())
                        && "Hotel Convenience Fee".equals(rule.getName())
        ));
    }

    @Test
    void createFeeRule_shouldHandleOptimisticLockingFailure() {

        mockNoOverlappingRule();

        when(feeRuleMapper.toEntity(request)).thenReturn(feeRule);

        when(feeRuleRepository.saveAndFlush(any(PlatformFeeRule.class)))
                .thenThrow(new OptimisticLockingFailureException(
                        "Concurrent modification"
                ));

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );
    }


    // SCOPE VALIDATION TESTS

    @Test
    void createFeeRule_shouldRejectGlobalScopeWithReferences() {

        request.setParentReferenceId(10L);

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createFeeRule_shouldRejectModuleScopeWithoutModule() {

        request.setScope(PricingScope.MODULE);

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );
    }

    @Test
    void createFeeRule_shouldRejectHotelScopeWhenHotelDoesNotExist() {

        request.setScope(PricingScope.HOTEL);
        request.setModule(PricingModule.HOTEL);
        request.setScopeReferenceId(10L);

        when(hotelRepository.existsById(10L)).thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createFeeRule_shouldRejectRoomTypeNotBelongingToHotel() {

        request.setScope(PricingScope.ROOM_TYPE);
        request.setModule(PricingModule.HOTEL);
        request.setParentReferenceId(10L);
        request.setScopeReferenceId(20L);

        when(hotelRepository.existsById(10L)).thenReturn(true);
        when(roomTypeRepository.findByIdAndHotelId(20L, 10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createFeeRule_shouldRejectUnsupportedBusScope() {

        request.setScope(PricingScope.BUS_ROUTE);
        request.setModule(PricingModule.BUS);
        request.setScopeReferenceId(10L);

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.createFeeRule(request)
        );
    }


    // UPDATE TESTS

    @Test
    void updateFeeRule_shouldUpdateSuccessfully() {

        mockCacheEviction();
        mockNoOverlappingRule();

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.of(feeRule));
        when(feeRuleRepository.saveAndFlush(feeRule))
                .thenReturn(feeRule);
        when(feeRuleMapper.toResponse(feeRule))
                .thenReturn(response);

        PlatformFeeRuleResponse result =
                platformFeeRuleService.updateFeeRule(1L, request);

        assertNotNull(result);

        verify(feeRuleMapper)
                .updateEntityFromRequest(request, feeRule);
        verify(feeRuleRepository).saveAndFlush(feeRule);
        verify(activeFeeRulesCache).clear();
    }

    @Test
    void updateFeeRule_shouldThrowWhenRuleNotFound() {

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> platformFeeRuleService.updateFeeRule(1L, request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateFeeRule_shouldRejectOverlappingRule() {

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.of(feeRule));

        when(feeRuleRepository.existsOverlappingRule(
                eq("HOTEL_CONVENIENCE"),
                eq(PricingScope.GLOBAL),
                isNull(),
                isNull(),
                isNull(),
                eq(today),
                isNull(),
                eq(1L)
        )).thenReturn(true);

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> platformFeeRuleService.updateFeeRule(1L, request)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateFeeRule_shouldRejectInvalidId() {

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.updateFeeRule(0L, request)
        );

        verify(feeRuleRepository, never()).findById(any());
    }

    @Test
    void updateFeeRule_shouldHandleOptimisticLockingFailure() {

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.of(feeRule));

        mockNoOverlappingRule();

        when(feeRuleRepository.saveAndFlush(feeRule))
                .thenThrow(new OptimisticLockingFailureException(
                        "Concurrent update"
                ));

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.updateFeeRule(1L, request)
        );
    }


    // GET BY ID TESTS

    @Test
    void getFeeRuleById_shouldReturnRule() {

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.of(feeRule));
        when(feeRuleMapper.toResponse(feeRule))
                .thenReturn(response);

        PlatformFeeRuleResponse result =
                platformFeeRuleService.getFeeRuleById(1L);

        assertNotNull(result);

        verify(feeRuleRepository).findById(1L);
        verify(feeRuleMapper).toResponse(feeRule);
    }

    @Test
    void getFeeRuleById_shouldThrowWhenNotFound() {

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> platformFeeRuleService.getFeeRuleById(1L)
        );
    }

    @Test
    void getFeeRuleById_shouldRejectInvalidId() {

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.getFeeRuleById(0L)
        );

        verify(feeRuleRepository, never()).findById(any());
    }


    // GET ALL TESTS

    @Test
    void getAllFeeRules_shouldReturnPaginatedRules() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<PlatformFeeRule> page =
                new PageImpl<>(List.of(feeRule));

        when(feeRuleRepository.findAll(pageable))
                .thenReturn(page);
        when(feeRuleMapper.toResponse(feeRule))
                .thenReturn(response);

        Page<PlatformFeeRuleResponse> result =
                platformFeeRuleService.getAllFeeRules(pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());

        verify(feeRuleRepository).findAll(pageable);
    }

    @Test
    void getAllFeeRules_shouldRejectNullPageable() {

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.getAllFeeRules(null)
        );

        verify(feeRuleRepository, never()).findAll(any(Pageable.class));
    }


    // ACTIVE RULE TESTS

    @Test
    void getActiveFeeRules_shouldReturnActiveRules() {

        when(feeRuleRepository.findActiveRulesForDate(today))
                .thenReturn(List.of(feeRule));
        when(feeRuleMapper.toResponse(feeRule))
                .thenReturn(response);

        List<PlatformFeeRuleResponse> result =
                platformFeeRuleService.getActiveFeeRules(today);

        assertNotNull(result);
        assertEquals(1, result.size());

        verify(feeRuleRepository).findActiveRulesForDate(today);
    }

    @Test
    void getActiveFeeRules_shouldReturnEmptyListWhenNoRulesExist() {

        when(feeRuleRepository.findActiveRulesForDate(today))
                .thenReturn(List.of());

        List<PlatformFeeRuleResponse> result =
                platformFeeRuleService.getActiveFeeRules(today);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getActiveFeeRules_shouldRejectNullDate() {

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.getActiveFeeRules(null)
        );

        verify(feeRuleRepository, never()).findActiveRulesForDate(any());
    }


    // DEACTIVATE TESTS

    @Test
    void deactivateFeeRule_shouldDeactivateSuccessfully() {

        mockCacheEviction();

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.of(feeRule));
        when(feeRuleRepository.saveAndFlush(feeRule))
                .thenReturn(feeRule);

        platformFeeRuleService.deactivateFeeRule(1L);

        assertFalse(feeRule.getActive());

        verify(feeRuleRepository).saveAndFlush(feeRule);
        verify(activeFeeRulesCache).clear();
    }

    @Test
    void deactivateFeeRule_shouldThrowWhenRuleNotFound() {

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> platformFeeRuleService.deactivateFeeRule(1L)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void deactivateFeeRule_shouldRejectAlreadyInactiveRule() {

        feeRule.setActive(false);

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.of(feeRule));

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.deactivateFeeRule(1L)
        );

        verify(feeRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void deactivateFeeRule_shouldRejectInvalidId() {

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.deactivateFeeRule(0L)
        );

        verify(feeRuleRepository, never()).findById(any());
    }

    @Test
    void deactivateFeeRule_shouldHandleOptimisticLockingFailure() {

        when(feeRuleRepository.findById(1L))
                .thenReturn(Optional.of(feeRule));

        doThrow(new OptimisticLockingFailureException(
                "Concurrent deactivation"
        )).when(feeRuleRepository).saveAndFlush(feeRule);

        assertThrows(
                BusinessException.class,
                () -> platformFeeRuleService.deactivateFeeRule(1L)
        );
    }
}
