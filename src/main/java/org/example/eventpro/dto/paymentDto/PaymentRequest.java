package org.example.eventpro.dto.paymentDto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class PaymentRequest {
    @NotBlank(message = "La clé d'idempotence est obligatoire")
    @Size(max = 100, message = "La clé d'idempotence ne doit pas dépasser 100 caractères")
    private String idempotencyKey;

    @NotNull(message = "Le montant est obligatoire")
    @DecimalMin(value = "0.00", message = "Le montant ne peut pas être négatif")
    private BigDecimal amount;

    private Boolean simulateFailure;
}
