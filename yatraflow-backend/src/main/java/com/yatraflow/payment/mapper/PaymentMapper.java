package com.yatraflow.payment.mapper;

import com.yatraflow.payment.dto.response.PaymentResponse;
import com.yatraflow.payment.entity.Payment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    PaymentResponse toResponse(Payment payment);
}
