package org.example.eventpro.controller;

import org.example.eventpro.advice.GlobalExceptionHandler;
import org.example.eventpro.dto.paymentDto.PaymentRequest;
import org.example.eventpro.dto.paymentDto.PaymentResponse;
import org.example.eventpro.entity.enums.PaymentStatus;
import org.example.eventpro.service.PaymentService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private PaymentController paymentController;

    private MockMvc mockMvc;
    private final UUID clientId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(paymentController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private String baseUrl() {
        return "/api/clients/" + clientId + "/reservations/7/payments";
    }

    @Test
    void pay_shouldReturn201() throws Exception {
        PaymentResponse response = PaymentResponse.builder().id(3L).reference("PAY-1").status(PaymentStatus.SUCCESS).build();
        when(paymentService.pay(eq(clientId), eq(7L), any(PaymentRequest.class))).thenReturn(response);

        mockMvc.perform(post(baseUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotencyKey\":\"pay-0001\",\"amount\":200.00,\"simulateFailure\":false}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    void pay_shouldReturn400WhenIdempotencyKeyIsBlank() throws Exception {
        mockMvc.perform(post(baseUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotencyKey\":\"\",\"amount\":200.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.idempotencyKey").exists());
    }

    @Test
    void getOwned_shouldReturn200() throws Exception {
        PaymentResponse response = PaymentResponse.builder().id(3L).status(PaymentStatus.SUCCESS).build();
        when(paymentService.getOwned(clientId, 7L, 3L)).thenReturn(response);

        mockMvc.perform(get(baseUrl() + "/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3));
    }
}
