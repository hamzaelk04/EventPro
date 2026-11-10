package org.example.eventpro.service;

import org.example.eventpro.dto.ticketCategoryDto.TicketCategoryRequest;
import org.example.eventpro.dto.ticketCategoryDto.TicketCategoryResponse;
import org.example.eventpro.entity.Event;
import org.example.eventpro.entity.TicketCategory;
import org.example.eventpro.entity.enums.EventStatus;
import org.example.eventpro.exception.eventException.InvalidEventStateException;
import org.example.eventpro.exception.userException.ResourceNotFoundException;
import org.example.eventpro.mapper.TicketCategoryMapper;
import org.example.eventpro.repository.EventRepository;
import org.example.eventpro.repository.TicketCategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketCategoryServiceTest {

    @Mock
    private TicketCategoryRepository categoryRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private TicketCategoryMapper categoryMapper;

    @InjectMocks
    private TicketCategoryService categoryService;

    private final UUID organizerId = UUID.randomUUID();

    private Event draftEvent() {
        return Event.builder()
                .id(1L)
                .title("Concert")
                .status(EventStatus.DRAFT)
                .startDate(LocalDateTime.now().plusDays(10))
                .endDate(LocalDateTime.now().plusDays(11))
                .build();
    }

    private TicketCategoryRequest request(String name, int quantity) {
        return TicketCategoryRequest.builder()
                .name(name)
                .unitPrice(new BigDecimal("100.00"))
                .totalQuantity(quantity)
                .build();
    }

    @Test
    void add_shouldCreateCategoryInEvent() {
        Event event = draftEvent();
        TicketCategoryRequest request = request(" VIP ", 50);
        TicketCategory mapped = TicketCategory.builder().name(" VIP ").unitPrice(new BigDecimal("100.00")).totalQuantity(50).build();
        TicketCategoryResponse response = TicketCategoryResponse.builder().id(2L).name("VIP").totalQuantity(50).build();

        when(eventRepository.findByIdAndOrganizerId(1L, organizerId)).thenReturn(Optional.of(event));
        when(categoryRepository.existsByEventIdAndNameIgnoreCase(1L, "VIP")).thenReturn(false);
        when(categoryMapper.toEntity(request)).thenReturn(mapped);
        when(categoryRepository.save(any(TicketCategory.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(categoryMapper.toResponse(any(TicketCategory.class))).thenReturn(response);

        TicketCategoryResponse result = categoryService.add(1L, organizerId, request);

        assertEquals("VIP", result.getName());
        assertEquals("VIP", mapped.getName());
        assertEquals(event, mapped.getEvent());
        verify(categoryRepository).save(mapped);
    }

    @Test
    void update_shouldChangeCategory() {
        Event event = draftEvent();
        TicketCategory category = TicketCategory.builder().id(2L).name("VIP").totalQuantity(50).event(event).build();
        TicketCategoryRequest request = request("VIP Gold", 100);
        TicketCategoryResponse response = TicketCategoryResponse.builder().id(2L).name("VIP Gold").totalQuantity(100).build();

        when(eventRepository.findByIdAndOrganizerId(1L, organizerId)).thenReturn(Optional.of(event));
        when(categoryRepository.findByIdAndEventIdForUpdate(2L, 1L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByEventIdAndNameIgnoreCaseAndIdNot(1L, "VIP Gold", 2L)).thenReturn(false);
        when(categoryMapper.toResponse(category)).thenReturn(response);

        TicketCategoryResponse result = categoryService.update(1L, 2L, organizerId, request);

        assertEquals("VIP Gold", result.getName());
        assertEquals("VIP Gold", category.getName());
        verify(categoryMapper).updateEntity(request, category);
    }

    @Test
    void update_shouldFailWhenCategoryDoesNotExist() {
        Event event = draftEvent();

        when(eventRepository.findByIdAndOrganizerId(1L, organizerId)).thenReturn(Optional.of(event));
        when(categoryRepository.findByIdAndEventIdForUpdate(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> categoryService.update(1L, 99L, organizerId, request("VIP", 50)));
    }

    @Test
    void delete_shouldRemoveCategoryFromDraftEvent() {
        Event event = draftEvent();
        TicketCategory category = TicketCategory.builder().id(2L).name("VIP").build();
        event.addTicketCategory(category);

        when(eventRepository.findByIdAndOrganizerId(1L, organizerId)).thenReturn(Optional.of(event));
        when(categoryRepository.findByIdAndEventId(2L, 1L)).thenReturn(Optional.of(category));

        categoryService.delete(1L, 2L, organizerId);

        assertTrue(event.getCategories().isEmpty());
        verify(categoryRepository).delete(category);
    }

    @Test
    void delete_shouldFailWhenEventIsPublished() {
        Event event = draftEvent();
        event.setStatus(EventStatus.PUBLISHED);

        when(eventRepository.findByIdAndOrganizerId(1L, organizerId)).thenReturn(Optional.of(event));

        assertThrows(InvalidEventStateException.class, () -> categoryService.delete(1L, 2L, organizerId));
        verify(categoryRepository, never()).delete(any(TicketCategory.class));
    }
}