package org.example.eventpro.service;

import org.example.eventpro.dto.reservationDto.ReservationLineRequest;
import org.example.eventpro.dto.reservationDto.ReservationRequest;
import org.example.eventpro.dto.reservationDto.ReservationResponse;
import org.example.eventpro.entity.Client;
import org.example.eventpro.entity.Event;
import org.example.eventpro.entity.Reservation;
import org.example.eventpro.entity.ReservationLine;
import org.example.eventpro.entity.TicketCategory;
import org.example.eventpro.entity.enums.EventStatus;
import org.example.eventpro.entity.enums.ReservationStatus;
import org.example.eventpro.exception.reservationException.InsufficientStockException;
import org.example.eventpro.exception.reservationException.InvalidReservationStateException;
import org.example.eventpro.mapper.ReservationMapper;
import org.example.eventpro.repository.ClientRepository;
import org.example.eventpro.repository.PromotionRepository;
import org.example.eventpro.repository.ReservationRepository;
import org.example.eventpro.repository.TicketCategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private TicketCategoryRepository categoryRepository;

    @Mock
    private PromotionRepository promotionRepository;

    @Mock
    private ReservationMapper reservationMapper;

    @InjectMocks
    private ReservationService reservationService;

    private final UUID clientId = UUID.randomUUID();
    private Client client;
    private TicketCategory category;

    @BeforeEach
    void setUp() {
        client = new Client();
        client.setId(clientId);

        LocalDateTime now = LocalDateTime.now();
        Event event = Event.builder()
                .id(1L)
                .title("Concert")
                .status(EventStatus.PUBLISHED)
                .saleOpeningDate(now.minusDays(1))
                .saleClosingDate(now.plusDays(5))
                .startDate(now.plusDays(10))
                .endDate(now.plusDays(11))
                .build();

        category = TicketCategory.builder()
                .id(10L)
                .name("VIP")
                .unitPrice(new BigDecimal("100.00"))
                .totalQuantity(10)
                .event(event)
                .build();
    }

    private ReservationRequest request(int quantity) {
        return ReservationRequest.builder()
                .lines(List.of(ReservationLineRequest.builder().categoryId(10L).quantity(quantity).build()))
                .build();
    }

    private Reservation reservationWithOneLine(ReservationStatus status) {
        category.reserve(2);
        Reservation reservation = Reservation.builder().id(7L).client(client).status(status).build();
        ReservationLine line = ReservationLine.builder().category(category).quantity(2).unitPrice(category.getUnitPrice()).build();
        line.calculateSubTotal();
        reservation.addLine(line);
        reservation.recalculateAmounts();
        return reservation;
    }

    @Test
    void create_shouldReservePlacesAndSaveReservation() {
        ReservationResponse response = ReservationResponse.builder().id(7L).status(ReservationStatus.PENDING_PAYMENT).build();

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(categoryRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(category));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reservationMapper.toResponse(any(Reservation.class))).thenReturn(response);

        ReservationResponse result = reservationService.create(clientId, request(2));

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepository).save(captor.capture());
        Reservation saved = captor.getValue();

        assertEquals(ReservationStatus.PENDING_PAYMENT, saved.getStatus());
        assertEquals(1, saved.getReservationLines().size());
        assertEquals(0, new BigDecimal("200.00").compareTo(saved.getSubTotal()));
        assertEquals(2, category.getReservedPlaces());
        assertEquals(7L, result.getId());
    }

    @Test
    void create_shouldFailWhenStockIsInsufficient() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(categoryRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(category));

        assertThrows(InsufficientStockException.class, () -> reservationService.create(clientId, request(20)));
        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void cancel_shouldReleasePlacesAndCancelReservation() {
        Reservation reservation = reservationWithOneLine(ReservationStatus.PENDING_PAYMENT);
        ReservationResponse response = ReservationResponse.builder().id(7L).status(ReservationStatus.CANCELLED).build();

        when(reservationRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(reservation));
        when(categoryRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(category));
        when(reservationMapper.toResponse(reservation)).thenReturn(response);

        ReservationResponse result = reservationService.cancel(7L, clientId);

        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        assertEquals(0, category.getReservedPlaces());
        assertEquals(ReservationStatus.CANCELLED, result.getStatus());
    }

    @Test
    void cancel_shouldFailWhenReservationIsNotPending() {
        Reservation reservation = reservationWithOneLine(ReservationStatus.CONFIRMED);

        when(reservationRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(reservation));

        assertThrows(InvalidReservationStateException.class, () -> reservationService.cancel(7L, clientId));
        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
    }
}