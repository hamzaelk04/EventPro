package org.example.eventpro.service;

import org.example.eventpro.dto.eventDto.EventCreateRequest;
import org.example.eventpro.dto.eventDto.EventResponse;
import org.example.eventpro.dto.eventDto.EventUpdateRequest;
import org.example.eventpro.dto.ticketCategoryDto.TicketCategoryRequest;
import org.example.eventpro.entity.Event;
import org.example.eventpro.entity.Organizer;
import org.example.eventpro.entity.TicketCategory;
import org.example.eventpro.entity.enums.EventStatus;
import org.example.eventpro.exception.userException.ResourceNotFoundException;
import org.example.eventpro.mapper.EventMapper;
import org.example.eventpro.mapper.TicketCategoryMapper;
import org.example.eventpro.repository.EventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserService userService;

    @Mock
    private EventMapper eventMapper;

    @Mock
    private TicketCategoryMapper ticketCategoryMapper;

    @InjectMocks
    private EventService eventService;

    private final UUID organizerId = UUID.randomUUID();
    private final LocalDateTime start = LocalDateTime.now().plusDays(10);
    private final LocalDateTime end = start.plusHours(3);

    @Test
    void create_shouldSaveEventAsDraftWithOrganizerAndCategories() {
        Organizer organizer = new Organizer();
        organizer.setId(organizerId);

        TicketCategoryRequest categoryRequest = TicketCategoryRequest.builder()
                .name(" VIP ")
                .unitPrice(new BigDecimal("100.00"))
                .totalQuantity(50)
                .build();

        EventCreateRequest request = EventCreateRequest.builder()
                .organizerId(organizerId)
                .title(" Concert ")
                .address("Casablanca")
                .startDate(start)
                .endDate(end)
                .saleOpeningDate(LocalDateTime.now().plusDays(1))
                .saleClosingDate(start.minusDays(1))
                .categories(List.of(categoryRequest))
                .build();

        Event mappedEvent = Event.builder().title(" Concert ").address("Casablanca").startDate(start).endDate(end).build();
        TicketCategory mappedCategory = TicketCategory.builder().name(" VIP ").unitPrice(new BigDecimal("100.00")).totalQuantity(50).build();
        EventResponse response = EventResponse.builder().id(1L).title("Concert").status(EventStatus.DRAFT).build();

        when(userService.getOrganizerEntity(organizerId)).thenReturn(organizer);
        when(eventMapper.toEntity(request)).thenReturn(mappedEvent);
        when(ticketCategoryMapper.toEntity(categoryRequest)).thenReturn(mappedCategory);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(eventMapper.toResponse(any(Event.class))).thenReturn(response);

        EventResponse result = eventService.create(request);

        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository).save(captor.capture());
        Event saved = captor.getValue();

        assertEquals(EventStatus.DRAFT, saved.getStatus());
        assertEquals(organizer, saved.getOrganizer());
        assertEquals("Concert", saved.getTitle());
        assertEquals(1, saved.getCategories().size());
        assertEquals("VIP", saved.getCategories().get(0).getName());
        assertEquals("Concert", result.getTitle());
    }

    @Test
    void update_shouldChangeDraftEvent() {
        Event event = Event.builder().id(1L).title("Old title").status(EventStatus.DRAFT).startDate(start).endDate(end).build();

        EventUpdateRequest request = EventUpdateRequest.builder()
                .title("New title")
                .address("Rabat")
                .startDate(start)
                .endDate(end)
                .saleOpeningDate(LocalDateTime.now().plusDays(1))
                .saleClosingDate(start.minusDays(1))
                .build();

        EventResponse response = EventResponse.builder().id(1L).title("New title").build();

        when(eventRepository.findByIdAndOrganizerId(1L, organizerId)).thenReturn(Optional.of(event));
        when(eventMapper.toResponse(event)).thenReturn(response);

        EventResponse result = eventService.update(1L, organizerId, request);

        assertEquals("New title", result.getTitle());
        verify(eventMapper).updateEntity(request, event);
    }

    @Test
    void update_shouldFailWhenEventDoesNotBelongToOrganizer() {
        EventUpdateRequest request = EventUpdateRequest.builder()
                .title("New title")
                .address("Rabat")
                .startDate(start)
                .endDate(end)
                .build();

        when(eventRepository.findByIdAndOrganizerId(99L, organizerId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> eventService.update(99L, organizerId, request));
    }

    @Test
    void cancel_shouldSwitchPublishedEventToCancelled() {
        Event event = Event.builder().id(1L).title("Concert").status(EventStatus.PUBLISHED).startDate(start).endDate(end).build();

        when(eventRepository.findByIdAndOrganizerId(1L, organizerId)).thenReturn(Optional.of(event));
        lenient().when(eventMapper.toResponse(event)).thenReturn(EventResponse.builder().id(1L).build());

        eventService.cancel(1L, organizerId);

        assertEquals(EventStatus.CANCELLED, event.getStatus());
    }
}