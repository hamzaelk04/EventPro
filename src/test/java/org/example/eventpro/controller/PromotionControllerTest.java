package org.example.eventpro.controller;

import org.example.eventpro.advice.GlobalExceptionHandler;
import org.example.eventpro.dto.promotionDto.PromotionRequest;
import org.example.eventpro.dto.promotionDto.PromotionResponse;
import org.example.eventpro.service.PromotionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PromotionControllerTest {

    @Mock
    private PromotionService promotionService;

    @InjectMocks
    private PromotionController promotionController;

    private MockMvc mockMvc;
    private final UUID organizerId = UUID.randomUUID();

    private static final String VALID_BODY = "{\"code\":\"SUMMER10\",\"reductionType\":\"PERCENTAGE\",\"reductionValue\":10,"
            + "\"startDate\":\"2026-11-10T00:00:00\",\"endDate\":\"2026-12-10T00:00:00\",\"usageLimit\":50}";

    private static final String BASE_URL = "/api/events/1/categories/10/promotions";

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(promotionController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void create_shouldReturn201() throws Exception {
        PromotionResponse response = PromotionResponse.builder().id(5L).code("SUMMER10").usageLimit(50).build();
        when(promotionService.create(eq(1L), eq(10L), eq(organizerId), any(PromotionRequest.class))).thenReturn(response);

        mockMvc.perform(post(BASE_URL)
                        .param("organizerId", organizerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.code").value("SUMMER10"));
    }

    @Test
    void create_shouldReturn400WhenCodeIsBlank() throws Exception {
        String body = VALID_BODY.replace("SUMMER10", "");

        mockMvc.perform(post(BASE_URL)
                        .param("organizerId", organizerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.code").exists());
    }

    @Test
    void update_shouldReturn200() throws Exception {
        PromotionResponse response = PromotionResponse.builder().id(5L).code("SUMMER10").usageLimit(50).build();
        when(promotionService.update(eq(1L), eq(10L), eq(5L), eq(organizerId), any(PromotionRequest.class))).thenReturn(response);

        mockMvc.perform(put(BASE_URL + "/5")
                        .param("organizerId", organizerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        mockMvc.perform(delete(BASE_URL + "/5")
                        .param("organizerId", organizerId.toString()))
                .andExpect(status().isNoContent());

        verify(promotionService).delete(1L, 10L, 5L, organizerId);
    }
}
