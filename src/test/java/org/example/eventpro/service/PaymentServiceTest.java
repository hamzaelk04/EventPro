package org.example.eventpro.service;

import org.example.eventpro.dto.paymentDto.PaymentRequest;
import org.example.eventpro.dto.paymentDto.PaymentResponse;
import org.example.eventpro.entity.Client;
import org.example.eventpro.entity.Payment;
import org.example.eventpro.entity.Reservation;
import org.example.eventpro.entity.ReservationLine;
import org.example.eventpro.entity.Ticket;
import org.example.eventpro.entity.TicketCategory;
import org.example.eventpro.entity.enums.PaymentStatus;
import org.example.eventpro.entity.enums.ReservationStatus;
import org.example.eventpro.exception.userException.ValidationException;
import org.example.eventpro.mapper.PaymentMapper;
import org.example.eventpro.repository.PaymentRepository;
import org.example.eventpro.repository.ReservationRepository;
import org.example.eventpro.repository.TicketCategoryRepository;
import org.example.eventpro.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private TicketCategoryRepository categoryRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private ReservationService reservationService;

    @Mock
    private PaymentMapper paymentMapper;

    @InjectMocks
    private PaymentService paymentService;

    @Captor
    private ArgumentCaptor<List<Ticket>> ticketsCaptor;

    private final UUID clientId = UUID.randomUUID();
    private TicketCategory category;
    private Reservation reservation;

    @BeforeEach
    void setUp() {
        Client client = new Client();
        client.setId(clientId);

        category = TicketCategory.builder()
                .id(10L)
                .name("VIP")
                .unitPrice(new BigDecimal("100.00"))
                .totalQuantity(10)
                .build();
        category.reserve(2);

        reservation = Reservation.builder()
                .id(7L)
                .client(client)
                .status(ReservationStatus.PENDING_PAYMENT)
                .dateExpiration(LocalDateTime.now().plusMinutes(10))
                .build();
        ReservationLine line = ReservationLine.builder().category(category).quantity(2).unitPrice(category.getUnitPrice()).build();
        line.calculateSubTotal();
        reservation.addLine(line);
        reservation.recalculateAmounts();
    }

    private PaymentRequest request(String key, String amount, boolean simulateFailure) {
        return PaymentRequest.builder()
                .idempotencyKey(key)
                .amount(new BigDecimal(amount))
                .simulateFailure(simulateFailure)
                .build();
    }

    @Test
    void pay_shouldConfirmReservationAndIssueTickets() {
        PaymentResponse response = PaymentResponse.builder().id(3L).status(PaymentStatus.SUCCESS).build();

        when(reservationRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(reservation));
        when(paymentRepository.findByIdempotencyKey("pay-0001")).thenReturn(Optional.empty());
        when(categoryRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(category));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentMapper.toResponse(any(Payment.class))).thenReturn(response);

        PaymentResponse result = paymentService.pay(clientId, 7L, request("pay-0001", "200.00", false));

        verify(ticketRepository).saveAll(ticketsCaptor.capture());
        assertEquals(2, ticketsCaptor.getValue().size());
        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        assertEquals(0, category.getReservedPlaces());
        assertEquals(2, category.getSoldPlaces());
        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
    }

    @Test
    void pay_shouldRecordFailedPaymentAndKeepReservationPending() {
        PaymentResponse response = PaymentResponse.builder().id(4L).status(PaymentStatus.FAILED).build();

        when(reservationRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(reservation));
        when(paymentRepository.findByIdempotencyKey("pay-0002")).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentMapper.toResponse(any(Payment.class))).thenReturn(response);

        paymentService.pay(clientId, 7L, request("pay-0002", "200.00", true));

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(captor.capture());
        assertEquals(PaymentStatus.FAILED, captor.getValue().getStatus());
        assertEquals(ReservationStatus.PENDING_PAYMENT, reservation.getStatus());
        assertEquals(2, category.getReservedPlaces());
        verifyNoInteractions(categoryRepository);
        verify(ticketRepository, never()).saveAll(any());
    }

    @Test
    void pay_shouldFailWhenAmountIsWrong() {
        when(reservationRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(reservation));
        when(paymentRepository.findByIdempotencyKey("pay-0003")).thenReturn(Optional.empty());

        assertThrows(ValidationException.class,
                () -> paymentService.pay(clientId, 7L, request("pay-0003", "150.00", false)));
        verify(paymentRepository, never()).save(any(Payment.class));
    }
}