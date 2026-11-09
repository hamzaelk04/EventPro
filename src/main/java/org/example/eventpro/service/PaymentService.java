package org.example.eventpro.service;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.example.eventpro.dto.paymentDto.PaymentRequest;
import org.example.eventpro.dto.paymentDto.PaymentResponse;
import org.example.eventpro.entity.*;
import org.example.eventpro.entity.enums.PaymentStatus;
import org.example.eventpro.entity.enums.ReservationStatus;
import org.example.eventpro.entity.enums.TicketStatus;
import org.example.eventpro.exception.IdempotencyConflictException;
import org.example.eventpro.exception.reservationException.InvalidReservationStateException;
import org.example.eventpro.exception.reservationException.ReservationExpiredException;
import org.example.eventpro.exception.userException.ResourceNotFoundException;
import org.example.eventpro.exception.userException.ValidationException;
import org.example.eventpro.mapper.PaymentMapper;
import org.example.eventpro.repository.PaymentRepository;
import org.example.eventpro.repository.ReservationRepository;
import org.example.eventpro.repository.TicketCategoryRepository;
import org.example.eventpro.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;
    private final TicketCategoryRepository categoryRepository;
    private final TicketRepository ticketRepository;
    private final ReservationService reservationService;
    private final PaymentMapper paymentMapper;

    @Transactional(noRollbackFor = ReservationExpiredException.class)
    public PaymentResponse pay(UUID clientId, Long reservationId, PaymentRequest request) {
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", reservationId));
        if (!reservation.getClient().getId().equals(clientId)) {
            throw new ResourceNotFoundException("Réservation", reservationId);
        }

        String key = request.getIdempotencyKey().trim();
        Optional<Payment> existing = paymentRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return replay(existing.get(), key, reservationId, request.getAmount());
        }

        if (reservation.getStatus() != ReservationStatus.PENDING_PAYMENT) {
            throw new InvalidReservationStateException(
                    "Seule une réservation en attente de paiement peut être payée (statut actuel : "
                            + reservation.getStatus() + ")");
        }

        if (reservation.isExpired()) {
            reservationService.releaseReservation(reservation);
            reservation.expirer();
            throw new ReservationExpiredException(reservationId);
        }

        BigDecimal total = reservation.totalAmount();
        if (request.getAmount().compareTo(total) != 0) {
            throw new ValidationException(
                    "Le montant payé (" + request.getAmount() + ") ne correspond pas au total de la réservation (" + total + ")");
        }

        LocalDateTime now = LocalDateTime.now();
        Payment payment = Payment.builder()
                .reference("PAY-" + UUID.randomUUID())
                .idempotencyKey(key)
                .amount(total)
                .paymentDate(now)
                .reservation(reservation)
                .build();

        if (Boolean.TRUE.equals(request.getSimulateFailure())) {
            payment.setStatus(PaymentStatus.FAILED);
            return paymentMapper.toResponse(paymentRepository.save(payment));
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        confirmSales(reservation);
        reservation.confirmer();
        issueTickets(reservation, now);

        return paymentMapper.toResponse(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getOwned(UUID clientId, Long reservationId, Long paymentId) {
        ensureReservationOwned(clientId, reservationId);
        Payment payment = paymentRepository.findByIdAndReservationId(paymentId, reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement", paymentId));
        return paymentMapper.toResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listByReservation(UUID clientId, Long reservationId) {
        ensureReservationOwned(clientId, reservationId);
        return paymentMapper.toResponseList(paymentRepository.findByReservationIdOrderByIdDesc(reservationId));
    }

    private void ensureReservationOwned(UUID clientId, Long reservationId) {
        reservationRepository.findByIdAndClientId(reservationId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", reservationId));
    }

    private PaymentResponse replay(Payment existing, String key, Long reservationId, @NotNull(message = "Le montant est obligatoire") @DecimalMin(value = "0.00", message = "Le montant ne peut pas être négatif") BigDecimal amount) {
        boolean sameCart = existing.getReservation().getId().equals(reservationId)
                && existing.getAmount().compareTo(amount) == 0;
        if (!sameCart) {
            throw new IdempotencyConflictException(key, reservationId);
        }
        return paymentMapper.toResponse(existing);
    }

    private void confirmSales(Reservation reservation) {
        List<ReservationLine> lines = reservation.getReservationLines().stream()
                .sorted(Comparator.comparing(line -> line.getCategory().getId()))
                .toList();
        for (ReservationLine line : lines) {
            Long categoryId = line.getCategory().getId();
            TicketCategory category = categoryRepository.findByIdForUpdate(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Catégorie", categoryId));
            category.confirmSale(line.getQuantity());
        }
    }

    private void issueTickets(Reservation reservation, LocalDateTime now) {
        List<Ticket> tickets = new ArrayList<>();
        for (ReservationLine line : reservation.getReservationLines()) {
            for (int i = 0; i < line.getQuantity(); i++) {
                tickets.add(Ticket.builder()
                        .code(UUID.randomUUID().toString())
                        .issueDate(now)
                        .status(TicketStatus.VALID)
                        .reservationLine(line)
                        .category(line.getCategory())
                        .build());
            }
        }
        ticketRepository.saveAll(tickets);
    }
}
