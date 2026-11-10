package org.example.eventpro.controller;

import org.example.eventpro.advice.GlobalExceptionHandler;
import org.example.eventpro.dto.eventDto.EventCreateRequest;
import org.example.eventpro.dto.eventDto.EventResponse;
import org.example.eventpro.dto.eventDto.EventUpdateRequest;
import org.example.eventpro.service.EventService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class EventControllerTest {

    @Mock
    private EventService eventService;

    @InjectMocks
    private EventController eventController;

    private MockMvc mockMvc;
    private final UUID organizerId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(eventController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private String createBody(String title) {
        return "{\"organizerId\":\"" + organizerId + "\",\"title\":\"" + title + "\",\"address\":\"Casablanca\","
                + "\"startDate\":\"2030-01-01T20:00:00\",\"endDate\":\"2030-01-01T23:00:00\","
                + "\"categories\":[{\"name\":\"VIP\",\"unitPrice\":100.00,\"totalQuantity\":50}]}";
    }

    private String updateBody() {
        return "{\"title\":\"New title\",\"address\":\"Rabat\","
                + "\"startDate\":\"2030-01-01T20:00:00\",\"endDate\":\"2030-01-01T23:00:00\"}";
    }

    @Test
    void create_shouldReturn201() throws Exception {
        EventResponse response = EventResponse.builder().id(1L).title("Concert").build();
        when(eventService.create(any(EventCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Concert")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Concert"));
    }

    @Test
    void create_shouldReturn400WhenTitleIsBlank() throws Exception {
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void update_shouldReturn200() throws Exception {
        EventResponse response = EventResponse.builder().id(1L).title("New title").build();
        when(eventService.update(eq(1L), eq(organizerId), any(EventUpdateRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/events/1")
                        .param("organizerId", organizerId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New title"));
    }

    @Test
    void cancel_shouldReturn200() throws Exception {
        mockMvc.perform(put("/api/events/1/cancel")
                        .param("organizerId", organizerId.toString()))
                .andExpect(status().isOk());

        verify(eventService).cancel(1L, organizerId);
    }
}
