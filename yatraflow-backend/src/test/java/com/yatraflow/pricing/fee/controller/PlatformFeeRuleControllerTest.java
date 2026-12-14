
package com.yatraflow.pricing.fee.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.fee.dto.PlatformFeeRuleRequest;
import com.yatraflow.pricing.fee.dto.PlatformFeeRuleResponse;
import com.yatraflow.pricing.fee.enums.FeeType;
import com.yatraflow.pricing.fee.service.PlatformFeeRuleService;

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


@WebMvcTest(PlatformFeeRuleController.class)
@AutoConfigureMockMvc(addFilters = false)
class PlatformFeeRuleControllerTest {

    private static final String BASE_URL =
            "/api/v1/admin/pricing/fee-rules";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PlatformFeeRuleService platformFeeRuleService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserService userService;

    private PlatformFeeRuleRequest request;

    private PlatformFeeRuleResponse response;


    @BeforeEach
    void setUp() {

        request = PlatformFeeRuleRequest.builder()
                .name("Hotel Convenience Fee")
                .feeCode("HOTEL_CONVENIENCE")
                .feeType(FeeType.FIXED)
                .amount(new BigDecimal("50.00"))
                .scope(PricingScope.GLOBAL)
                .effectiveFrom(LocalDate.now().plusDays(1))
                .active(true)
                .priority(1)
                .build();

        response = new PlatformFeeRuleResponse(
                1L,
                "Hotel Convenience Fee",
                "HOTEL_CONVENIENCE",
                FeeType.FIXED,
                new BigDecimal("50.00"),
                PricingScope.GLOBAL,
                null,
                null,
                null,
                LocalDate.now().plusDays(1),
                null,
                true,
                1,
                0L,
                Instant.now(),
                Instant.now()
        );
    }


    // CREATE

    @Test
    void createFeeRule_shouldReturn201() throws Exception {

        when(platformFeeRuleService.createFeeRule(any()))
                .thenReturn(response);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Hotel Convenience Fee"))
                .andExpect(jsonPath("$.feeCode")
                        .value("HOTEL_CONVENIENCE"));

        verify(platformFeeRuleService).createFeeRule(any());
    }


    @Test
    void createFeeRule_shouldReturn400ForInvalidRequest() throws Exception {

        request.setName("");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(platformFeeRuleService, never()).createFeeRule(any());
    }


    // UPDATE

    @Test
    void updateFeeRule_shouldReturn200() throws Exception {

        when(platformFeeRuleService.updateFeeRule(
                eq(1L), any(PlatformFeeRuleRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(platformFeeRuleService)
                .updateFeeRule(eq(1L), any(PlatformFeeRuleRequest.class));
    }


    // GET BY ID

    @Test
    void getFeeRuleById_shouldReturn200() throws Exception {

        when(platformFeeRuleService.getFeeRuleById(1L))
                .thenReturn(response);

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.feeCode")
                        .value("HOTEL_CONVENIENCE"));

        verify(platformFeeRuleService).getFeeRuleById(1L);
    }


    @Test
    void getFeeRuleById_shouldReturn400ForInvalidId() throws Exception {

        mockMvc.perform(get(BASE_URL + "/0"))
                .andExpect(status().isBadRequest());

        verify(platformFeeRuleService, never()).getFeeRuleById(any());
    }


    // GET ALL WITH PAGINATION

    @Test
    void getAllFeeRules_shouldReturn200WithPagination() throws Exception {

        when(platformFeeRuleService.getAllFeeRules(any(Pageable.class)))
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
                .andExpect(jsonPath("$.content[0].id").value(1));

        verify(platformFeeRuleService)
                .getAllFeeRules(any(Pageable.class));
    }


    // GET ACTIVE RULES

    @Test
    void getActiveFeeRules_shouldReturn200() throws Exception {

        LocalDate date = LocalDate.now();

        when(platformFeeRuleService.getActiveFeeRules(date))
                .thenReturn(List.of(response));

        mockMvc.perform(get(BASE_URL + "/active")
                        .param("date", date.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));

        verify(platformFeeRuleService).getActiveFeeRules(date);
    }


    @Test
    void getActiveFeeRules_shouldReturn400ForInvalidDate() throws Exception {

        mockMvc.perform(get(BASE_URL + "/active")
                        .param("date", "invalid-date"))
                .andExpect(status().isBadRequest());

        verify(platformFeeRuleService, never())
                .getActiveFeeRules(any());
    }


    // DEACTIVATE

    @Test
    void deactivateFeeRule_shouldReturn204() throws Exception {

        doNothing().when(platformFeeRuleService)
                .deactivateFeeRule(1L);

        mockMvc.perform(patch(BASE_URL + "/1/deactivate"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(platformFeeRuleService).deactivateFeeRule(1L);
    }


    @Test
    void deactivateFeeRule_shouldReturn400ForInvalidId() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/0/deactivate"))
                .andExpect(status().isBadRequest());

        verify(platformFeeRuleService, never())
                .deactivateFeeRule(any());
    }
}
