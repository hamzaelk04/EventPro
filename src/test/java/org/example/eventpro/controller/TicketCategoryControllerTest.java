package org.example.eventpro.controller;

import org.example.eventpro.advice.GlobalExceptionHandler;
import org.example.eventpro.dto.ticketCategoryDto.TicketCategoryRequest;
import org.example.eventpro.dto.ticketCategoryDto.TicketCategoryResponse;
import org.example.eventpro.service.TicketCategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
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
class TicketCategoryControllerTest {

    @Mock
    private TicketCategoryService categoryService;

    @InjectMocks
    private TicketCategoryController categoryController;

    private MockMvc mockMvc;
    private final UUID organizerId = UUID.randomUUID();

    private static final String VALID_BODY = "{\"name\":\"VIP\",\"unitPrice\":100.00,\"totalQuantity\":50}";

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(categoryController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void add_shouldReturn201() throws Exception {
        TicketCategoryResponse response = TicketCategoryResponse.builder()
                .id(2L).name("VIP").unitPrice(new BigDecimal("100.00")).totalQuantity(50).availablePlaces(50).build();
        when(categoryService.add(eq(1L), eq(organizerId), any(TicketCategoryRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/events/1/categories")
                        .param("organizerId", organizerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.name").value("VIP"));
    }

    @Test
    void add_shouldReturn400WhenNameIsBlank() throws Exception {
        mockMvc.perform(post("/api/events/1/categories")
                        .param("organizerId", organizerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"unitPrice\":100.00,\"totalQuantity\":50}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void update_shouldReturn200() throws Exception {
        TicketCategoryResponse response = TicketCategoryResponse.builder().id(2L).name("VIP").totalQuantity(50).build();
        when(categoryService.update(eq(1L), eq(2L), eq(organizerId), any(TicketCategoryRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/events/1/categories/2")
                        .param("organizerId", organizerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("VIP"));
    }

    @Test
    void delete_shouldReturn204() throws Exception {
        mockMvc.perform(delete("/api/events/1/categories/2")
                        .param("organizerId", organizerId.toString()))
                .andExpect(status().isNoContent());

        verify(categoryService).delete(1L, 2L, organizerId);
    }
}
