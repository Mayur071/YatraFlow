
package com.yatraflow.offer.promotion.service;

import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceAlreadyExistsException;
import com.yatraflow.exception.ResourceNotFoundException;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleRequest;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleResponse;
import com.yatraflow.offer.promotion.entity.AutomaticPromotionRule;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.offer.promotion.mapper.AutomaticPromotionRuleMapper;
import com.yatraflow.offer.promotion.repository.AutomaticPromotionRuleRepository;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
class AutomaticPromotionRuleServiceImplTest {

    @Mock
    private AutomaticPromotionRuleRepository promotionRepository;

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private HotelRoomTypeRepository roomTypeRepository;

    @Mock
    private AutomaticPromotionRuleMapper promotionMapper;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private AutomaticPromotionRuleServiceImpl promotionService;

    private AutomaticPromotionRuleRequest request;
    private AutomaticPromotionRule promotion;
    private AutomaticPromotionRuleResponse response;

    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {

        request = AutomaticPromotionRuleRequest.builder()
                .name("Summer Sale")
                .promotionCode("SUMMER2026")
                .discountType(PromotionDiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .maximumDiscountAmount(new BigDecimal("1000.00"))
                .minimumBookingAmount(new BigDecimal("5000.00"))
                .scope(PricingScope.GLOBAL)
                .stackingPolicy(PromotionStackingPolicy.EXCLUSIVE)
                .effectiveFrom(today)
                .effectiveTo(null)
                .active(true)
                .priority(10)
                .build();

        promotion = AutomaticPromotionRule.builder()
                .id(1L)
                .name("Summer Sale")
                .promotionCode("SUMMER2026")
                .discountType(PromotionDiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .maximumDiscountAmount(new BigDecimal("1000.00"))
                .minimumBookingAmount(new BigDecimal("5000.00"))
                .scope(PricingScope.GLOBAL)
                .stackingPolicy(PromotionStackingPolicy.EXCLUSIVE)
                .effectiveFrom(today)
                .active(true)
                .priority(10)
                .build();

        response = mock(AutomaticPromotionRuleResponse.class);
    }


    // CREATE PROMOTION TESTS

    @Test
    void createPromotion_shouldCreatePromotionSuccessfully() {

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.empty());

        when(promotionMapper.toEntity(request))
                .thenReturn(promotion);

        when(promotionRepository.saveAndFlush(any(AutomaticPromotionRule.class)))
                .thenReturn(promotion);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        AutomaticPromotionRuleResponse result =
                promotionService.createPromotion(request);

        assertNotNull(result);

        verify(promotionRepository)
                .findByPromotionCodeIgnoreCase("SUMMER2026");

        verify(promotionRepository)
                .saveAndFlush(promotion);

        verify(promotionMapper).toResponse(promotion);
    }

    @Test
    void createPromotion_shouldNormalizePromotionCodeAndName() {

        request.setName("  Summer Sale  ");
        request.setPromotionCode(" summer2026 ");

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.empty());

        when(promotionMapper.toEntity(request))
                .thenReturn(promotion);

        when(promotionRepository.saveAndFlush(any(AutomaticPromotionRule.class)))
                .thenReturn(promotion);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        promotionService.createPromotion(request);

        verify(promotionRepository).saveAndFlush(argThat(saved ->
                "Summer Sale".equals(saved.getName())
                        && "SUMMER2026".equals(saved.getPromotionCode())
        ));
    }

    @Test
    void createPromotion_shouldRejectNullRequest() {

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(null)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldRejectDuplicatePromotionCode() {

        AutomaticPromotionRule existingPromotion =
                AutomaticPromotionRule.builder()
                        .id(2L)
                        .promotionCode("SUMMER2026")
                        .build();

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.of(existingPromotion));

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldRejectPercentageDiscountAbove100() {

        request.setDiscountValue(new BigDecimal("101.00"));

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldAllowPercentageDiscountOf100() {

        request.setDiscountValue(new BigDecimal("100.00"));

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.empty());

        when(promotionMapper.toEntity(request))
                .thenReturn(promotion);

        when(promotionRepository.saveAndFlush(any(AutomaticPromotionRule.class)))
                .thenReturn(promotion);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        assertNotNull(promotionService.createPromotion(request));
    }

    @Test
    void createPromotion_shouldRejectMaximumDiscountForFixedPromotion() {

        request.setDiscountType(PromotionDiscountType.FIXED);
        request.setMaximumDiscountAmount(new BigDecimal("500.00"));

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldRejectNegativeMinimumBookingAmount() {

        request.setMinimumBookingAmount(new BigDecimal("-100.00"));

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldRejectInvalidEffectiveDateRange() {

        request.setEffectiveFrom(today);
        request.setEffectiveTo(today.minusDays(1));

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldRejectEffectiveStartDateInPast() {

        request.setEffectiveFrom(today.minusDays(1));

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldRejectNegativePriority() {

        request.setPriority(-1);

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldRejectOptimisticLockingFailure() {

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.empty());

        when(promotionMapper.toEntity(request))
                .thenReturn(promotion);

        when(promotionRepository.saveAndFlush(any(AutomaticPromotionRule.class)))
                .thenThrow(new OptimisticLockingFailureException(
                        "Concurrent creation"
                ));

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );
    }


    // SCOPE VALIDATION TESTS

    @Test
    void createPromotion_shouldRejectGlobalScopeWithReferences() {

        request.setParentReferenceId(10L);

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldRejectModuleScopeWithoutModule() {

        request.setScope(PricingScope.MODULE);

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldCreateModuleScopePromotion() {

        request.setScope(PricingScope.MODULE);
        request.setModule(PricingModule.HOTEL);

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.empty());

        when(promotionMapper.toEntity(request))
                .thenReturn(promotion);

        when(promotionRepository.saveAndFlush(any(AutomaticPromotionRule.class)))
                .thenReturn(promotion);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        assertNotNull(promotionService.createPromotion(request));
    }

    @Test
    void createPromotion_shouldRejectHotelWhenHotelDoesNotExist() {

        request.setScope(PricingScope.HOTEL);
        request.setModule(PricingModule.HOTEL);
        request.setScopeReferenceId(10L);

        when(hotelRepository.existsById(10L))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldCreateHotelScopePromotion() {

        request.setScope(PricingScope.HOTEL);
        request.setModule(PricingModule.HOTEL);
        request.setScopeReferenceId(10L);

        when(hotelRepository.existsById(10L))
                .thenReturn(true);

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.empty());

        when(promotionMapper.toEntity(request))
                .thenReturn(promotion);

        when(promotionRepository.saveAndFlush(any(AutomaticPromotionRule.class)))
                .thenReturn(promotion);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        assertNotNull(promotionService.createPromotion(request));
    }

    @Test
    void createPromotion_shouldRejectRoomTypeNotBelongingToHotel() {

        request.setScope(PricingScope.ROOM_TYPE);
        request.setModule(PricingModule.HOTEL);
        request.setParentReferenceId(10L);
        request.setScopeReferenceId(20L);

        when(hotelRepository.existsById(10L))
                .thenReturn(true);

        when(roomTypeRepository.findByIdAndHotelId(20L, 10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldRejectInvalidFlightScopeModule() {

        request.setScope(PricingScope.FLIGHT_ROUTE);
        request.setModule(PricingModule.HOTEL);
        request.setScopeReferenceId(10L);

        assertThrows(
                BusinessException.class,
                () -> promotionService.createPromotion(request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void createPromotion_shouldAcceptValidFlightScopeConfiguration() {

        request.setScope(PricingScope.FLIGHT_ROUTE);
        request.setModule(PricingModule.FLIGHT);
        request.setScopeReferenceId(10L);

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.empty());

        when(promotionMapper.toEntity(request))
                .thenReturn(promotion);

        when(promotionRepository.saveAndFlush(any(AutomaticPromotionRule.class)))
                .thenReturn(promotion);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        assertNotNull(promotionService.createPromotion(request));
    }

    @Test
    void createPromotion_shouldAcceptValidTrainScopeConfiguration() {

        request.setScope(PricingScope.TRAIN_QUOTA);
        request.setModule(PricingModule.TRAIN);
        request.setScopeReferenceId(10L);

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.empty());

        when(promotionMapper.toEntity(request))
                .thenReturn(promotion);

        when(promotionRepository.saveAndFlush(any(AutomaticPromotionRule.class)))
                .thenReturn(promotion);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        assertNotNull(promotionService.createPromotion(request));
    }


    // UPDATE PROMOTION TESTS

    @Test
    void updatePromotion_shouldUpdateSuccessfully() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.saveAndFlush(promotion))
                .thenReturn(promotion);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        AutomaticPromotionRuleResponse result =
                promotionService.updatePromotion(1L, request);

        assertNotNull(result);

        verify(promotionRepository).saveAndFlush(promotion);

        assertEquals("Summer Sale", promotion.getName());
        assertEquals("SUMMER2026", promotion.getPromotionCode());
    }

    @Test
    void updatePromotion_shouldThrowWhenPromotionNotFound() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> promotionService.updatePromotion(1L, request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void updatePromotion_shouldRejectDuplicatePromotionCode() {

        AutomaticPromotionRule anotherPromotion =
                AutomaticPromotionRule.builder()
                        .id(2L)
                        .promotionCode("SUMMER2026")
                        .build();

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.of(anotherPromotion));

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> promotionService.updatePromotion(1L, request)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void updatePromotion_shouldAllowExistingPromotionCode() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.saveAndFlush(promotion))
                .thenReturn(promotion);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        assertNotNull(promotionService.updatePromotion(1L, request));
    }

    @Test
    void updatePromotion_shouldRejectInvalidId() {

        assertThrows(
                BusinessException.class,
                () -> promotionService.updatePromotion(0L, request)
        );

        verify(promotionRepository, never()).findById(any());
    }

    @Test
    void updatePromotion_shouldHandleOptimisticLockingFailure() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.findByPromotionCodeIgnoreCase("SUMMER2026"))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.saveAndFlush(promotion))
                .thenThrow(new OptimisticLockingFailureException(
                        "Concurrent update"
                ));

        assertThrows(
                BusinessException.class,
                () -> promotionService.updatePromotion(1L, request)
        );
    }


    // GET PROMOTION BY ID TESTS

    @Test
    void getPromotionById_shouldReturnPromotion() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        AutomaticPromotionRuleResponse result =
                promotionService.getPromotionById(1L);

        assertNotNull(result);

        verify(promotionRepository).findById(1L);
        verify(promotionMapper).toResponse(promotion);
    }

    @Test
    void getPromotionById_shouldThrowWhenNotFound() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> promotionService.getPromotionById(1L)
        );
    }

    @Test
    void getPromotionById_shouldRejectInvalidId() {

        assertThrows(
                BusinessException.class,
                () -> promotionService.getPromotionById(0L)
        );

        verify(promotionRepository, never()).findById(any());
    }


    // GET ALL PROMOTIONS TESTS

    @Test
    void getAllPromotions_shouldReturnPaginatedPromotions() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<AutomaticPromotionRule> page =
                new PageImpl<>(List.of(promotion));

        when(promotionRepository.findAll(pageable))
                .thenReturn(page);

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        Page<AutomaticPromotionRuleResponse> result =
                promotionService.getAllPromotions(pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());

        verify(promotionRepository).findAll(pageable);
        verify(promotionMapper).toResponse(promotion);
    }

    @Test
    void getAllPromotions_shouldRejectNullPageable() {

        assertThrows(
                BusinessException.class,
                () -> promotionService.getAllPromotions(null)
        );

        verify(promotionRepository, never()).findAll(any(Pageable.class));
    }


    // ACTIVE PROMOTIONS TESTS

    @Test
    void getActivePromotions_shouldReturnActivePromotions() {

        when(promotionRepository.findActivePromotions(today))
                .thenReturn(List.of(promotion));

        when(promotionMapper.toResponse(promotion))
                .thenReturn(response);

        List<AutomaticPromotionRuleResponse> result =
                promotionService.getActivePromotions(today);

        assertNotNull(result);
        assertEquals(1, result.size());

        verify(promotionRepository).findActivePromotions(today);
        verify(promotionMapper).toResponse(promotion);
    }

    @Test
    void getActivePromotions_shouldReturnEmptyListWhenNoPromotionsExist() {

        when(promotionRepository.findActivePromotions(today))
                .thenReturn(List.of());

        List<AutomaticPromotionRuleResponse> result =
                promotionService.getActivePromotions(today);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getActivePromotions_shouldRejectNullDate() {

        assertThrows(
                BusinessException.class,
                () -> promotionService.getActivePromotions(null)
        );

        verify(promotionRepository, never()).findActivePromotions(any());
    }


    // DEACTIVATE PROMOTION TESTS

    @Test
    void deactivatePromotion_shouldDeactivateSuccessfully() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.saveAndFlush(promotion))
                .thenReturn(promotion);

        promotionService.deactivatePromotion(1L);

        assertFalse(promotion.getActive());

        verify(promotionRepository).saveAndFlush(promotion);
    }

    @Test
    void deactivatePromotion_shouldThrowWhenPromotionNotFound() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> promotionService.deactivatePromotion(1L)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void deactivatePromotion_shouldRejectAlreadyInactivePromotion() {

        promotion.setActive(false);

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        assertThrows(
                BusinessException.class,
                () -> promotionService.deactivatePromotion(1L)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void deactivatePromotion_shouldRejectInvalidId() {

        assertThrows(
                BusinessException.class,
                () -> promotionService.deactivatePromotion(0L)
        );

        verify(promotionRepository, never()).findById(any());
    }

    @Test
    void deactivatePromotion_shouldHandleOptimisticLockingFailure() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.saveAndFlush(promotion))
                .thenThrow(new OptimisticLockingFailureException(
                        "Concurrent deactivation"
                ));

        assertThrows(
                BusinessException.class,
                () -> promotionService.deactivatePromotion(1L)
        );
    }


    // ACTIVATE PROMOTION TESTS

    @Test
    void activatePromotion_shouldActivateSuccessfully() {

        promotion.setActive(false);

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.saveAndFlush(promotion))
                .thenReturn(promotion);

        promotionService.activatePromotion(1L);

        assertTrue(promotion.getActive());

        verify(promotionRepository).saveAndFlush(promotion);
    }

    @Test
    void activatePromotion_shouldThrowWhenPromotionNotFound() {

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> promotionService.activatePromotion(1L)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void activatePromotion_shouldRejectAlreadyActivePromotion() {

        promotion.setActive(true);

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        assertThrows(
                BusinessException.class,
                () -> promotionService.activatePromotion(1L)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void activatePromotion_shouldRejectExpiredPromotion() {

        promotion.setActive(false);
        promotion.setEffectiveTo(today.minusDays(1));

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        assertThrows(
                BusinessException.class,
                () -> promotionService.activatePromotion(1L)
        );

        verify(promotionRepository, never()).saveAndFlush(any());
    }

    @Test
    void activatePromotion_shouldRejectInvalidId() {

        assertThrows(
                BusinessException.class,
                () -> promotionService.activatePromotion(0L)
        );

        verify(promotionRepository, never()).findById(any());
    }

    @Test
    void activatePromotion_shouldHandleOptimisticLockingFailure() {

        promotion.setActive(false);

        when(promotionRepository.findById(1L))
                .thenReturn(Optional.of(promotion));

        when(promotionRepository.saveAndFlush(promotion))
                .thenThrow(new OptimisticLockingFailureException(
                        "Concurrent activation"
                ));

        assertThrows(
                BusinessException.class,
                () -> promotionService.activatePromotion(1L)
        );
    }
}
