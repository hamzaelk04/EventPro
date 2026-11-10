package org.example.eventpro.controller;

import org.example.eventpro.advice.GlobalExceptionHandler;
import org.example.eventpro.dto.reservationDto.ReservationRequest;
import org.example.eventpro.dto.reservationDto.ReservationResponse;
import org.example.eventpro.entity.enums.ReservationStatus;
import org.example.eventpro.service.ReservationService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReservationControllerTest {

    @Mock
    private ReservationService reservationService;

    @InjectMocks
    private ReservationController reservationController;

    private MockMvc mockMvc;
    private final UUID clientId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(reservationController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void create_shouldReturn201() throws Exception {
        ReservationResponse response = ReservationResponse.builder().id(7L).status(ReservationStatus.PENDING_PAYMENT).build();
        when(reservationService.create(eq(clientId), any(ReservationRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/clients/" + clientId + "/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"categoryId\":10,\"quantity\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
    }

    @Test
    void create_shouldReturn400WhenLinesAreEmpty() throws Exception {
        mockMvc.perform(post("/api/clients/" + clientId + "/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.lines").exists());
    }

    @Test
    void cancel_shouldReturn200() throws Exception {
        ReservationResponse response = ReservationResponse.builder().id(7L).status(ReservationStatus.CANCELLED).build();
        when(reservationService.cancel(7L, clientId)).thenReturn(response);

        mockMvc.perform(post("/api/clients/" + clientId + "/reservations/7/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}
