package org.example.eventpro.mapper;

import org.example.eventpro.dto.paymentDto.PaymentResponse;
import org.example.eventpro.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(source = "reservation.id", target = "reservationId")
    @Mapping(source = "reservation.status", target = "reservationStatus")
    PaymentResponse toResponse(Payment payment);

    List<PaymentResponse> toResponseList(List<Payment> payments);
}