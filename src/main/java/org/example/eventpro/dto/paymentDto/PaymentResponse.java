package org.example.eventpro.dto.paymentDto;

import lombok.*;
import org.example.eventpro.entity.enums.PaymentStatus;
import org.example.eventpro.entity.enums.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {
    private Long id;
    private String reference;
    private String idempotencyKey;
    private BigDecimal amount;
    private LocalDateTime paymentDate;
    private PaymentStatus status;
    private Long reservationId;
    private ReservationStatus reservationStatus;
}
