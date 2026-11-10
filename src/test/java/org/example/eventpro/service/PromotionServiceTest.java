package org.example.eventpro.service;

import org.example.eventpro.dto.promotionDto.PromotionRequest;
import org.example.eventpro.dto.promotionDto.PromotionResponse;
import org.example.eventpro.entity.Event;
import org.example.eventpro.entity.Organizer;
import org.example.eventpro.entity.Promotion;
import org.example.eventpro.entity.TicketCategory;
import org.example.eventpro.entity.enums.EventStatus;
import org.example.eventpro.entity.enums.ReductionType;
import org.example.eventpro.exception.eventException.InvalidEventStateException;
import org.example.eventpro.exception.userException.ResourceNotFoundException;
import org.example.eventpro.mapper.PromotionMapper;
import org.example.eventpro.repository.PromotionRepository;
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
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PromotionServiceTest {

    @Mock
    private PromotionRepository promotionRepository;

    @Mock
    private TicketCategoryRepository categoryRepository;

    @Mock
    private PromotionMapper promotionMapper;

    @InjectMocks
    private PromotionService promotionService;

    private final UUID organizerId = UUID.randomUUID();
    private TicketCategory category;

    @BeforeEach
    void setUp() {
        Organizer organizer = new Organizer();
        organizer.setId(organizerId);
        Event event = Event.builder().id(1L).title("Concert").status(EventStatus.DRAFT).organizer(organizer).build();
        category = TicketCategory.builder().id(10L).name("VIP").event(event).build();
    }

    private PromotionRequest request(String code, int usageLimit) {
        return PromotionRequest.builder()
                .code(code)
                .reductionType(ReductionType.PERCENTAGE)
                .reductionValue(new BigDecimal("10"))
                .startDate(LocalDateTime.now())
                .endDate(LocalDateTime.now().plusDays(30))
                .usageLimit(usageLimit)
                .build();
    }

    private Promotion existingPromotion(int usageCount) {
        return Promotion.builder()
                .id(5L)
                .code("SUMMER10")
                .reductionType(ReductionType.PERCENTAGE)
                .reductionValue(new BigDecimal("10"))
                .usageLimit(50)
                .usageCount(usageCount)
                .ticketCategory(category)
                .build();
    }

    @Test
    void create_shouldSavePromotionWithUppercaseCode() {
        PromotionRequest request = request(" summer10 ", 50);
        PromotionResponse response = PromotionResponse.builder().id(5L).code("SUMMER10").build();

        when(categoryRepository.findById(10L)).thenReturn(Optional.of(category));
        when(promotionRepository.existsByTicketCategoryIdAndCodeIgnoreCase(10L, "SUMMER10")).thenReturn(false);
        when(promotionMapper.toEntity(request)).thenReturn(Promotion.builder().build());
        when(promotionRepository.save(any(Promotion.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(promotionMapper.toResponse(any(Promotion.class))).thenReturn(response);

        PromotionResponse result = promotionService.create(1L, 10L, organizerId, request);

        ArgumentCaptor<Promotion> captor = ArgumentCaptor.forClass(Promotion.class);
        verify(promotionRepository).save(captor.capture());
        assertEquals("SUMMER10", captor.getValue().getCode());
        assertEquals(category, captor.getValue().getTicketCategory());
        assertEquals("SUMMER10", result.getCode());
    }

    @Test
    void update_shouldChangePromotion() {
        Promotion promotion = existingPromotion(0);
        PromotionRequest request = request("winter20", 100);
        PromotionResponse response = PromotionResponse.builder().id(5L).code("WINTER20").usageLimit(100).build();

        when(promotionRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(promotion));
        when(promotionRepository.existsByTicketCategoryIdAndCodeIgnoreCaseAndIdNot(10L, "WINTER20", 5L)).thenReturn(false);
        when(promotionMapper.toResponse(promotion)).thenReturn(response);

        PromotionResponse result = promotionService.update(1L, 10L, 5L, organizerId, request);

        assertEquals("WINTER20", promotion.getCode());
        assertEquals("WINTER20", result.getCode());
        verify(promotionMapper).updateEntity(request, promotion);
    }

    @Test
    void update_shouldFailWhenUsageLimitIsBelowUsageCount() {
        Promotion promotion = existingPromotion(5);

        when(promotionRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(promotion));
        when(promotionRepository.existsByTicketCategoryIdAndCodeIgnoreCaseAndIdNot(10L, "SUMMER10", 5L)).thenReturn(false);

        assertThrows(InvalidEventStateException.class,
                () -> promotionService.update(1L, 10L, 5L, organizerId, request("SUMMER10", 3)));
    }

    @Test
    void delete_shouldRemoveUnusedPromotion() {
        Promotion promotion = existingPromotion(0);

        when(promotionRepository.findByIdAndTicketCategoryEventOrganizerId(5L, organizerId)).thenReturn(Optional.of(promotion));

        promotionService.delete(1L, 10L, 5L, organizerId);

        verify(promotionRepository).delete(promotion);
    }

    @Test
    void delete_shouldFailWhenPromotionAlreadyUsed() {
        Promotion promotion = existingPromotion(2);

        when(promotionRepository.findByIdAndTicketCategoryEventOrganizerId(5L, organizerId)).thenReturn(Optional.of(promotion));

        assertThrows(InvalidEventStateException.class, () -> promotionService.delete(1L, 10L, 5L, organizerId));
        verify(promotionRepository, never()).delete(any(Promotion.class));
    }

    @Test
    void delete_shouldFailWhenPromotionDoesNotExist() {
        when(promotionRepository.findByIdAndTicketCategoryEventOrganizerId(99L, organizerId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> promotionService.delete(1L, 10L, 99L, organizerId));
    }
}