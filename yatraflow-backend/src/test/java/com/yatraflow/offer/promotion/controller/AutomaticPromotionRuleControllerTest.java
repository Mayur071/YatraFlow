
package com.yatraflow.offer.promotion.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleRequest;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleResponse;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
import com.yatraflow.offer.promotion.service.AutomaticPromotionRuleService;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.security.jwt.JwtService;
import com.yatraflow.user.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(AutomaticPromotionRuleController.class)
@AutoConfigureMockMvc(addFilters = false)
class AutomaticPromotionRuleControllerTest {

    private static final String BASE_URL =
            "/api/v1/admin/pricing/promotions";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AutomaticPromotionRuleService promotionService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserService userService;

    private AutomaticPromotionRuleRequest request;

    private AutomaticPromotionRuleResponse response;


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
                .effectiveFrom(LocalDate.now().plusDays(1))
                .active(true)
                .priority(10)
                .build();

        response = new AutomaticPromotionRuleResponse(
                1L,
                "Summer Sale",
                "SUMMER2026",
                PromotionDiscountType.PERCENTAGE,
                new BigDecimal("10.00"),
                new BigDecimal("1000.00"),
                new BigDecimal("5000.00"),
                PricingScope.GLOBAL,
                null,
                null,
                null,
                PromotionStackingPolicy.EXCLUSIVE,
                LocalDate.now().plusDays(1),
                null,
                true,
                10,
                0L,
                Instant.now(),
                Instant.now()
        );
    }


    // CREATE PROMOTION

    @Test
    void createPromotion_shouldReturn201() throws Exception {

        when(promotionService.createPromotion(any()))
                .thenReturn(response);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Summer Sale"))
                .andExpect(jsonPath("$.promotionCode")
                        .value("SUMMER2026"))
                .andExpect(jsonPath("$.discountType")
                        .value("PERCENTAGE"));

        verify(promotionService).createPromotion(any());
    }


    @Test
    void createPromotion_shouldReturn400ForInvalidRequest() throws Exception {

        request.setName("");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(promotionService, never()).createPromotion(any());
    }


    @Test
    void createPromotion_shouldReturn400ForMissingRequiredFields() throws Exception {

        request.setPromotionCode(null);
        request.setDiscountType(null);
        request.setDiscountValue(null);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(promotionService, never()).createPromotion(any());
    }


    // UPDATE PROMOTION

    @Test
    void updatePromotion_shouldReturn200() throws Exception {

        when(promotionService.updatePromotion(
                eq(1L), any(AutomaticPromotionRuleRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.promotionCode")
                        .value("SUMMER2026"));

        verify(promotionService)
                .updatePromotion(eq(1L), any(AutomaticPromotionRuleRequest.class));
    }


    @Test
    void updatePromotion_shouldReturn400ForInvalidId() throws Exception {

        mockMvc.perform(put(BASE_URL + "/0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(promotionService, never())
                .updatePromotion(any(), any());
    }


    @Test
    void updatePromotion_shouldReturn400ForInvalidRequest() throws Exception {

        request.setName("");

        mockMvc.perform(put(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(promotionService, never())
                .updatePromotion(any(), any());
    }


    // GET PROMOTION BY ID

    @Test
    void getPromotionById_shouldReturn200() throws Exception {

        when(promotionService.getPromotionById(1L))
                .thenReturn(response);

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Summer Sale"))
                .andExpect(jsonPath("$.promotionCode")
                        .value("SUMMER2026"));

        verify(promotionService).getPromotionById(1L);
    }


    @Test
    void getPromotionById_shouldReturn400ForInvalidId() throws Exception {

        mockMvc.perform(get(BASE_URL + "/0"))
                .andExpect(status().isBadRequest());

        verify(promotionService, never())
                .getPromotionById(any());
    }


    // GET ALL PROMOTIONS WITH PAGINATION

    @Test
    void getAllPromotions_shouldReturn200WithPagination() throws Exception {

        when(promotionService.getAllPromotions(any(Pageable.class)))
                .thenReturn(new PageImpl<>(
                        List.of(response),
                        PageRequest.of(0, 20),
                        1
                ));

        mockMvc.perform(get(BASE_URL)
                        .param("page", "0")
                        .param("size", "20")
                        .param("sort", "priority,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].promotionCode")
                        .value("SUMMER2026"));

        verify(promotionService)
                .getAllPromotions(any(Pageable.class));
    }


    // GET ACTIVE PROMOTIONS

    @Test
    void getActivePromotions_shouldReturn200() throws Exception {

        LocalDate date = LocalDate.now();

        when(promotionService.getActivePromotions(date))
                .thenReturn(List.of(response));

        mockMvc.perform(get(BASE_URL + "/active")
                        .param("date", date.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].promotionCode")
                        .value("SUMMER2026"));

        verify(promotionService).getActivePromotions(date);
    }


    @Test
    void getActivePromotions_shouldReturn400ForInvalidDate() throws Exception {

        mockMvc.perform(get(BASE_URL + "/active")
                        .param("date", "invalid-date"))
                .andExpect(status().isBadRequest());

        verify(promotionService, never())
                .getActivePromotions(any());
    }


    @Test
    void getActivePromotions_shouldReturn400WhenDateIsMissing() throws Exception {

        mockMvc.perform(get(BASE_URL + "/active"))
                .andExpect(status().isBadRequest());

        verify(promotionService, never())
                .getActivePromotions(any());
    }


    // ACTIVATE PROMOTION

    @Test
    void activatePromotion_shouldReturn204() throws Exception {

        doNothing().when(promotionService)
                .activatePromotion(1L);

        mockMvc.perform(patch(BASE_URL + "/1/activate"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(promotionService).activatePromotion(1L);
    }


    @Test
    void activatePromotion_shouldReturn400ForInvalidId() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/0/activate"))
                .andExpect(status().isBadRequest());

        verify(promotionService, never())
                .activatePromotion(any());
    }


    // DEACTIVATE PROMOTION

    @Test
    void deactivatePromotion_shouldReturn204() throws Exception {

        doNothing().when(promotionService)
                .deactivatePromotion(1L);

        mockMvc.perform(patch(BASE_URL + "/1/deactivate"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(promotionService).deactivatePromotion(1L);
    }


    @Test
    void deactivatePromotion_shouldReturn400ForInvalidId() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/0/deactivate"))
                .andExpect(status().isBadRequest());

        verify(promotionService, never())
                .deactivatePromotion(any());
    }
}
