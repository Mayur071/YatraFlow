package com.yatraflow.pricing.tax.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yatraflow.pricing.enums.PricingScope;
import com.yatraflow.pricing.tax.dto.TaxRuleRequest;
import com.yatraflow.pricing.tax.dto.TaxRuleResponse;
import com.yatraflow.pricing.tax.enums.TaxTreatment;
import com.yatraflow.pricing.tax.service.TaxRuleService;
import com.yatraflow.security.jwt.JwtService;
import com.yatraflow.user.service.UserService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaxRuleController.class)
@AutoConfigureMockMvc(addFilters = false)
class TaxRuleControllerTest {

    private static final String BASE_URL =
            "/api/v1/admin/pricing/tax-rules";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaxRuleService taxRuleService;

    // Existing project security dependencies
    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserService userService;

    private TaxRuleRequest validRequest() {

        TaxRuleRequest request = new TaxRuleRequest();

        request.setName("GST Standard");
        request.setTaxCode("GST_STANDARD");
        request.setScope(PricingScope.GLOBAL);
        request.setRate(new BigDecimal("18.00"));
        request.setTreatment(TaxTreatment.EXCLUSIVE);
        request.setEffectiveFrom(LocalDate.now());
        request.setActive(true);
        request.setPriority(10);

        return request;
    }

    private TaxRuleResponse response() {

        return new TaxRuleResponse(
                1L,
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

    // 1. CREATE TAX RULE API

    @Test
    void createTaxRule_shouldReturn201() throws Exception {

        when(taxRuleService.createTaxRule(any()))
                .thenReturn(response());

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                objectMapper.writeValueAsString(
                                        validRequest()
                                )
                        ))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("GST Standard"))
                .andExpect(jsonPath("$.taxCode").value("GST_STANDARD"));

        verify(taxRuleService)
                .createTaxRule(any(TaxRuleRequest.class));
    }

    @Test
    void createTaxRule_withInvalidRequest_shouldReturn400()
            throws Exception {

        TaxRuleRequest request = new TaxRuleRequest();

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                objectMapper.writeValueAsString(request)
                        ))
                .andExpect(status().isBadRequest());

        verify(taxRuleService, never())
                .createTaxRule(any());
    }

    // 2. UPDATE TAX RULE API

    @Test
    void updateTaxRule_shouldReturn200() throws Exception {

        when(taxRuleService.updateTaxRule(eq(1L), any()))
                .thenReturn(response());

        mockMvc.perform(put(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                objectMapper.writeValueAsString(
                                        validRequest()
                                )
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.taxCode").value("GST_STANDARD"));

        verify(taxRuleService)
                .updateTaxRule(eq(1L), any(TaxRuleRequest.class));
    }

    @Test
    void updateTaxRule_withInvalidId_shouldReturn400()
            throws Exception {

        mockMvc.perform(put(BASE_URL + "/0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                objectMapper.writeValueAsString(
                                        validRequest()
                                )
                        ))
                .andExpect(status().isBadRequest());

        verify(taxRuleService, never())
                .updateTaxRule(anyLong(), any());
    }

    // 3. GET TAX RULE BY ID API

    @Test
    void getTaxRuleById_shouldReturn200() throws Exception {

        when(taxRuleService.getTaxRuleById(1L))
                .thenReturn(response());

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("GST Standard"));

        verify(taxRuleService).getTaxRuleById(1L);
    }

    @Test
    void getTaxRuleById_withInvalidId_shouldReturn400()
            throws Exception {

        mockMvc.perform(get(BASE_URL + "/0"))
                .andExpect(status().isBadRequest());

        verify(taxRuleService, never())
                .getTaxRuleById(anyLong());
    }

    // 4. GET ALL TAX RULES API

    @Test
    void getAllTaxRules_shouldReturnPaginatedResponse()
            throws Exception {

        when(taxRuleService.getAllTaxRules(any()))
                .thenReturn(
                        new PageImpl<>(
                                List.of(response()),
                                PageRequest.of(0, 20),
                                1
                        )
                );

        mockMvc.perform(get(BASE_URL)
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        verify(taxRuleService).getAllTaxRules(any());
    }

    // 5. GET ACTIVE TAX RULES API

    @Test
    void getActiveTaxRules_shouldReturnActiveRules()
            throws Exception {

        LocalDate date = LocalDate.of(2026, 12, 12);

        when(taxRuleService.getActiveTaxRules(date))
                .thenReturn(List.of(response()));

        mockMvc.perform(get(BASE_URL + "/active")
                        .param("date", date.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].taxCode").value("GST_STANDARD"));

        verify(taxRuleService).getActiveTaxRules(date);
    }

    @Test
    void getActiveTaxRules_withInvalidDate_shouldReturn400()
            throws Exception {

        mockMvc.perform(get(BASE_URL + "/active")
                        .param("date", "12-12-2026"))
                .andExpect(status().isBadRequest());

        verify(taxRuleService, never())
                .getActiveTaxRules(any());
    }

    // 6. DEACTIVATE TAX RULE API

    @Test
    void deactivateTaxRule_shouldReturn204() throws Exception {

        doNothing()
                .when(taxRuleService)
                .deactivateTaxRule(1L);

        mockMvc.perform(patch(BASE_URL + "/1/deactivate"))
                .andExpect(status().isNoContent());

        verify(taxRuleService).deactivateTaxRule(1L);
    }

    @Test
    void deactivateTaxRule_withInvalidId_shouldReturn400()
            throws Exception {

        mockMvc.perform(patch(BASE_URL + "/0/deactivate"))
                .andExpect(status().isBadRequest());

        verify(taxRuleService, never())
                .deactivateTaxRule(anyLong());
    }
}