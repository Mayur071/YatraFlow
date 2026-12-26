
package com.yatraflow.offer.coupon.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yatraflow.offer.coupon.dto.CouponRequest;
import com.yatraflow.offer.coupon.dto.CouponResponse;
import com.yatraflow.offer.coupon.enums.CouponStatus;
import com.yatraflow.offer.coupon.service.CouponService;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.enums.PromotionStackingPolicy;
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
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CouponController.class)
@AutoConfigureMockMvc(addFilters = false)
class CouponControllerTest {

    private static final String BASE_URL = "/api/v1/admin/coupons";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CouponService couponService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserService userService;

    private CouponRequest request;
    private CouponResponse response;

    @Autowired
    private CouponController couponController;

    @Test
    void debugCouponServiceInjection() {
        assertNotNull(couponController);
        assertNotNull(couponService);
        assertNotNull(
                ReflectionTestUtils.getField(couponController, "couponService")
        );
    }

    @BeforeEach
    void setUp() {

        request = CouponRequest.builder()
                .code("SAVE100")
                .name("Save 100")
                .description("Flat discount")
                .discountType(PromotionDiscountType.FIXED)
                .discountValue(new BigDecimal("100.00"))
                .minimumBookingAmount(new BigDecimal("1000.00"))
                .scope(PricingScope.GLOBAL)
                .stackingPolicy(PromotionStackingPolicy.EXCLUSIVE)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(30))
                .usageLimit(100)
                .status(CouponStatus.ACTIVE)
                .build();

        response = new CouponResponse(
                1L,
                "SAVE100",
                "Save 100",
                "Flat discount",
                PromotionDiscountType.FIXED,
                new BigDecimal("100.00"),
                null,
                new BigDecimal("1000.00"),
                PricingScope.GLOBAL,
                null,
                null,
                null,
                PromotionStackingPolicy.EXCLUSIVE,
                LocalDate.now(),
                LocalDate.now().plusDays(30),
                100,
                0,
                CouponStatus.ACTIVE,
                0L,
                Instant.now(),
                Instant.now()
        );
    }

    // CREATE

    @Test
    void createCoupon_shouldReturn201() throws Exception {

        when(couponService.createCoupon(any()))
                .thenReturn(response);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("SAVE100"))
                .andExpect(jsonPath("$.discountType").value("FIXED"));

        verify(couponService).createCoupon(any());
    }

    @Test
    void createCoupon_shouldReturn400ForInvalidRequest() throws Exception {

        request.setCode("");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(couponService, never()).createCoupon(any());
    }

    @Test
    void createCoupon_shouldReturn400ForMissingRequiredFields() throws Exception {

        request.setCode(null);
        request.setDiscountType(null);
        request.setDiscountValue(null);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(couponService, never()).createCoupon(any());
    }

    // UPDATE

    @Test
    void updateCoupon_shouldReturn200() throws Exception {

        when(couponService.updateCoupon(eq(1L), any()))
                .thenReturn(response);

        mockMvc.perform(put(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SAVE100"));

        verify(couponService).updateCoupon(eq(1L), any());
    }

    @Test
    void updateCoupon_shouldReturn400ForInvalidId() throws Exception {

        mockMvc.perform(put(BASE_URL + "/0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(couponService, never()).updateCoupon(any(), any());
    }

    // GET BY ID

    @Test
    void getCouponById_shouldReturn200() throws Exception {

        when(couponService.getCouponById(1L))
                .thenReturn(response);

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.code").value("SAVE100"));
    }

    @Test
    void getCouponById_shouldReturn400ForInvalidId() throws Exception {

        mockMvc.perform(get(BASE_URL + "/0"))
                .andExpect(status().isBadRequest());

        verify(couponService, never()).getCouponById(any());
    }

    // PAGINATION

    @Test
    void getAllCoupons_shouldReturnPagedResults() throws Exception {

        when(couponService.getAllCoupons(any()))
                .thenReturn(new PageImpl<>(
                        List.of(response),
                        PageRequest.of(0, 10),
                        1
                ));

        mockMvc.perform(get(BASE_URL)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].code").value("SAVE100"))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        verify(couponService).getAllCoupons(any());
    }

    // ACTIVATE

    @Test
    void activateCoupon_shouldReturn204() throws Exception {

        doNothing().when(couponService).activateCoupon(1L);

        mockMvc.perform(patch(BASE_URL + "/1/activate"))
                .andExpect(status().isNoContent());

        verify(couponService).activateCoupon(1L);
    }

    // DEACTIVATE

    @Test
    void deactivateCoupon_shouldReturn204() throws Exception {

        doNothing().when(couponService).deactivateCoupon(1L);

        mockMvc.perform(patch(BASE_URL + "/1/deactivate"))
                .andExpect(status().isNoContent());

        verify(couponService).deactivateCoupon(1L);
    }

    @Test
    void deactivateCoupon_shouldReturn400ForInvalidId() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/0/deactivate"))
                .andExpect(status().isBadRequest());

        verify(couponService, never()).deactivateCoupon(any());
    }
}
