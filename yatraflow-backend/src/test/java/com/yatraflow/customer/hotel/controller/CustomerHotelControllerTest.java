
package com.yatraflow.customer.hotel.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yatraflow.customer.hotel.dto.response.HotelPriceCalculationResponse;
import com.yatraflow.customer.hotel.service.CustomerHotelService;
import com.yatraflow.customer.hotel.service.HotelPricingService;
import com.yatraflow.security.jwt.JwtService;
import com.yatraflow.user.service.UserService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CustomerHotelController.class)
@AutoConfigureMockMvc(addFilters = false)
public class CustomerHotelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CustomerHotelService customerHotelService;

    @MockitoBean
    private HotelPricingService hotelPricingService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserService userService;


    private static final String PRICE_URL = "/api/v1/customer/hotels/1/room-types/10/price";


    void calculateHotelPrice_shouldReturn200() throws Exception {

        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = checkIn.plusDays(2);

        String request = """
                {
                    "checkInDate": "%s",
                    "checkOutDate": "%s",
                    "adults": 2,
                    "children": 1,
                    "rooms": 1
                }
                """.formatted(checkIn, checkOut);

        HotelPriceCalculationResponse response =
                new HotelPriceCalculationResponse(
                        1L,
                        10L,

                        checkIn,
                        checkOut,

                        2,
                        2,
                        1,
                        1,

                        new BigDecimal("10000.00"),
                        new BigDecimal("1000.00"),
                        new BigDecimal("600.00"),

                        new BigDecimal("11600.00"),
                        new BigDecimal("0.00"),
                        new BigDecimal("11600.00"),
                        new BigDecimal("0.00"),
                        new BigDecimal("0.00"),
                        new BigDecimal("11600.00"),

                        List.of(
                                new HotelPriceCalculationResponse.NightlyPriceBreakdown(
                                        checkIn,
                                        new BigDecimal("5000.00"),
                                        new BigDecimal("500.00"),
                                        new BigDecimal("300.00"),
                                        new BigDecimal("5800.00")
                                )
                        ),

                        List.of()
                );


        when(hotelPricingService.calculatePrice(eq(1L),eq(10L),any())).thenReturn(response);

        mockMvc.perform(post(PRICE_URL).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hotelId").value(1))
                .andExpect(jsonPath("$.roomTypeId").value(10))
                .andExpect(jsonPath("$.totalNights").value(2))
                .andExpect(jsonPath("$.totalAmount").value(11600));

        verify(hotelPricingService).calculatePrice(
                eq(1L),
                eq(10L),
                any()
        );
    }

    @Test
    void calculateHotelPrice_withInvalidRequest_shouldReturn400()
            throws Exception {

        String request = """
                {
                    "checkInDate": "%s",
                    "checkOutDate": "%s",
                    "adults": 0,
                    "children": 1,
                    "rooms": 1
                }
                """.formatted(
                LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(12)
        );

        mockMvc.perform(post(PRICE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verify(hotelPricingService, never())
                .calculatePrice(any(), any(), any());
    }
}
