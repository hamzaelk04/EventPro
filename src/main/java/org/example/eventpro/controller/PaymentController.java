package org.example.eventpro.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.eventpro.dto.paymentDto.PaymentRequest;
import org.example.eventpro.dto.paymentDto.PaymentResponse;
import org.example.eventpro.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/clients/{clientId}/reservations/{reservationId}/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Simulated payment of a reservation")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @Operation(summary = "Pay a reservation",
            description = "Simulated payment with an idempotency key. Success turns reserved places into sold places and issues the tickets. simulateFailure=true records a FAILED payment and keeps the reservation PENDING_PAYMENT.")
    public ResponseEntity<PaymentResponse> pay(@PathVariable UUID clientId,
                                               @PathVariable Long reservationId,
                                               @Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.pay(clientId, reservationId, request);
        URI location = URI.create("/api/clients/" + clientId + "/reservations/" + reservationId + "/payments/" + response.getId());
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{paymentId}")
    @Operation(summary = "Get one payment of my reservation")
    public ResponseEntity<PaymentResponse> getOwned(@PathVariable UUID clientId,
                                                    @PathVariable Long reservationId,
                                                    @PathVariable Long paymentId) {
        return ResponseEntity.ok(paymentService.getOwned(clientId, reservationId, paymentId));
    }

    @GetMapping
    @Operation(summary = "List the payments of my reservation", description = "Most recent first.")
    public ResponseEntity<List<PaymentResponse>> listByReservation(@PathVariable UUID clientId,
                                                                   @PathVariable Long reservationId) {
        return ResponseEntity.ok(paymentService.listByReservation(clientId, reservationId));
    }
}
