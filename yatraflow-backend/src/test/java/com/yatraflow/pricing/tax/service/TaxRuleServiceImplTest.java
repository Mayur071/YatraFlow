package com.yatraflow.pricing.tax.service;

import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceAlreadyExistsException;
import com.yatraflow.exception.ResourceNotFoundException;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.tax.dto.TaxRuleRequest;
import com.yatraflow.pricing.tax.dto.TaxRuleResponse;
import com.yatraflow.pricing.tax.entity.TaxRule;
import com.yatraflow.pricing.tax.enums.TaxTreatment;
import com.yatraflow.pricing.tax.mapper.TaxRuleMapper;
import com.yatraflow.pricing.tax.repository.TaxRuleRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaxRuleServiceImplTest {

    @Mock
    private TaxRuleRepository taxRuleRepository;

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private HotelRoomTypeRepository roomTypeRepository;

    @Mock
    private TaxRuleMapper taxRuleMapper;

    @InjectMocks
    private TaxRuleServiceImpl taxRuleService;

    private TaxRuleRequest validRequest() {

        TaxRuleRequest request = new TaxRuleRequest();

        request.setName(" GST Standard ");
        request.setTaxCode(" gst_standard ");
        request.setScope(PricingScope.GLOBAL);
        request.setRate(new BigDecimal("18.00"));
        request.setTreatment(TaxTreatment.EXCLUSIVE);
        request.setEffectiveFrom(LocalDate.now());
        request.setActive(true);
        request.setPriority(10);

        return request;
    }

    private TaxRuleResponse response(Long id) {

        return new TaxRuleResponse(
                id,
                "GST Standard",
                "GST_STANDARD",
                PricingScope.GLOBAL,
                null, // module
                null, // parentReferenceId
                null, // scopeReferenceId
                new BigDecimal("18.00"),
                TaxTreatment.EXCLUSIVE,
                false, // appliesToFees
                LocalDate.now(),
                null,
                true,
                10,
                0L,
                null,
                null
        );
    }

    // 1. CREATE TAX RULE

    @Test
    void createTaxRule_shouldCreateSuccessfully() {

        TaxRuleRequest request = validRequest();

        TaxRule mappedEntity = new TaxRule();
        TaxRule savedEntity = new TaxRule();

        savedEntity.setId(1L);
        savedEntity.setName("GST Standard");
        savedEntity.setTaxCode("GST_STANDARD");

        when(taxRuleMapper.toEntity(request))
                .thenReturn(mappedEntity);

        when(taxRuleRepository.save(mappedEntity))
                .thenReturn(savedEntity);

        when(taxRuleMapper.toResponse(savedEntity))
                .thenReturn(response(1L));

        TaxRuleResponse result =
                taxRuleService.createTaxRule(request);

        assertNotNull(result);
        assertEquals(1L, result.id());

        assertEquals("GST Standard", mappedEntity.getName());
        assertEquals("GST_STANDARD", mappedEntity.getTaxCode());

        verify(taxRuleRepository).save(mappedEntity);

        verify(taxRuleRepository).existsOverlappingRule(
                eq("GST_STANDARD"),
                eq(PricingScope.GLOBAL),
                isNull(),
                isNull(),
                isNull(),
                eq(request.getEffectiveFrom()),
                isNull(),
                isNull()
        );
    }

    @Test
    void createTaxRule_shouldRejectOverlappingRule() {

        TaxRuleRequest request = validRequest();

        when(taxRuleRepository.existsOverlappingRule(
                anyString(), any(), isNull(),
                isNull(), isNull(), any(), isNull(), isNull()
        )).thenReturn(true);

        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> taxRuleService.createTaxRule(request)
        );

        verify(taxRuleRepository, never()).save(any());
        verifyNoInteractions(taxRuleMapper);
    }

    @Test
    void createTaxRule_shouldSkipOverlapCheckForInactiveRule() {

        TaxRuleRequest request = validRequest();
        request.setActive(false);

        TaxRule mappedEntity = new TaxRule();
        TaxRule savedEntity = new TaxRule();
        savedEntity.setId(2L);

        when(taxRuleMapper.toEntity(request))
                .thenReturn(mappedEntity);

        when(taxRuleRepository.save(mappedEntity))
                .thenReturn(savedEntity);

        when(taxRuleMapper.toResponse(savedEntity))
                .thenReturn(response(2L));

        TaxRuleResponse result =
                taxRuleService.createTaxRule(request);

        assertEquals(2L, result.id());

        verify(taxRuleRepository, never()).existsOverlappingRule(
                anyString(), any(), any(), any(),
                any(), any(), any(), any()
        );
    }

    @Test
    void createTaxRule_shouldRejectInvalidDateRange() {

        TaxRuleRequest request = validRequest();

        request.setEffectiveTo(
                request.getEffectiveFrom().minusDays(1)
        );

        assertThrows(
                BusinessException.class,
                () -> taxRuleService.createTaxRule(request)
        );

        verify(taxRuleRepository, never()).save(any());
    }

    @Test
    void createTaxRule_shouldRejectInvalidGlobalScopeConfiguration() {

        TaxRuleRequest request = validRequest();
        request.setScopeReferenceId(100L);

        assertThrows(
                BusinessException.class,
                () -> taxRuleService.createTaxRule(request)
        );

        verify(taxRuleRepository, never()).save(any());
    }

    // 2. UPDATE TAX RULE

    @Test
    void updateTaxRule_shouldUpdateSuccessfully() {

        TaxRuleRequest request = validRequest();

        TaxRule existingEntity = new TaxRule();
        existingEntity.setId(1L);

        when(taxRuleRepository.findById(1L))
                .thenReturn(Optional.of(existingEntity));

        when(taxRuleRepository.saveAndFlush(existingEntity))
                .thenReturn(existingEntity);

        when(taxRuleMapper.toResponse(existingEntity))
                .thenReturn(response(1L));

        TaxRuleResponse result =
                taxRuleService.updateTaxRule(1L, request);

        assertNotNull(result);
        assertEquals(1L, result.id());

        verify(taxRuleMapper).updateEntityFromRequest(
                request,
                existingEntity
        );

        verify(taxRuleRepository).saveAndFlush(existingEntity);
    }

    @Test
    void updateTaxRule_shouldThrowWhenRuleNotFound() {

        when(taxRuleRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taxRuleService.updateTaxRule(
                        99L,
                        validRequest()
                )
        );

        verify(taxRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateTaxRule_shouldHandleOptimisticLockFailure() {

        TaxRuleRequest request = validRequest();
        TaxRule existingEntity = new TaxRule();

        when(taxRuleRepository.findById(1L))
                .thenReturn(Optional.of(existingEntity));

        when(taxRuleRepository.saveAndFlush(existingEntity))
                .thenThrow(
                        mock(OptimisticLockingFailureException.class)
                );

        assertThrows(
                BusinessException.class,
                () -> taxRuleService.updateTaxRule(1L, request)
        );
    }

    // 3. GET TAX RULE

    @Test
    void getTaxRuleById_shouldReturnRule() {

        TaxRule entity = new TaxRule();

        when(taxRuleRepository.findById(1L))
                .thenReturn(Optional.of(entity));

        when(taxRuleMapper.toResponse(entity))
                .thenReturn(response(1L));

        TaxRuleResponse result =
                taxRuleService.getTaxRuleById(1L);

        assertEquals(1L, result.id());
    }

    @Test
    void getTaxRuleById_shouldThrowWhenNotFound() {

        when(taxRuleRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> taxRuleService.getTaxRuleById(99L)
        );
    }

    // 4. PAGINATED TAX RULES

    @Test
    void getAllTaxRules_shouldReturnPaginatedRules() {

        TaxRule entity = new TaxRule();

        when(taxRuleRepository.findAll(PageRequest.of(0, 10)))
                .thenReturn(
                        new PageImpl<>(List.of(entity))
                );

        when(taxRuleMapper.toResponse(entity))
                .thenReturn(response(1L));

        var result = taxRuleService.getAllTaxRules(
                PageRequest.of(0, 10)
        );

        assertEquals(1, result.getTotalElements());
        assertEquals(1L, result.getContent().get(0).id());
    }

    // 5. ACTIVE TAX RULES

    @Test
    void getActiveTaxRules_shouldReturnRulesForDate() {

        LocalDate date = LocalDate.now();
        TaxRule entity = new TaxRule();

        when(taxRuleRepository.findActiveRulesForDate(date))
                .thenReturn(List.of(entity));

        when(taxRuleMapper.toResponse(entity))
                .thenReturn(response(1L));

        List<TaxRuleResponse> result =
                taxRuleService.getActiveTaxRules(date);

        assertEquals(1, result.size());

        verify(taxRuleRepository)
                .findActiveRulesForDate(date);
    }

    @Test
    void getActiveTaxRules_shouldRejectNullDate() {

        assertThrows(
                BusinessException.class,
                () -> taxRuleService.getActiveTaxRules(null)
        );

        verify(taxRuleRepository, never())
                .findActiveRulesForDate(any());
    }

    // 6. DEACTIVATE TAX RULE

    @Test
    void deactivateTaxRule_shouldDeactivateSuccessfully() {

        TaxRule entity = new TaxRule();
        entity.setId(1L);
        entity.setActive(true);

        when(taxRuleRepository.findById(1L))
                .thenReturn(Optional.of(entity));

        when(taxRuleRepository.save(entity))
                .thenReturn(entity);

        assertDoesNotThrow(
                () -> taxRuleService.deactivateTaxRule(1L)
        );

        assertFalse(entity.getActive());

        verify(taxRuleRepository).save(entity);
    }

    @Test
    void deactivateTaxRule_shouldRejectAlreadyInactiveRule() {

        TaxRule entity = new TaxRule();
        entity.setActive(false);

        when(taxRuleRepository.findById(1L))
                .thenReturn(Optional.of(entity));

        assertThrows(
                BusinessException.class,
                () -> taxRuleService.deactivateTaxRule(1L)
        );

        verify(taxRuleRepository, never()).save(any());
    }
}