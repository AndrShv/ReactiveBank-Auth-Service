package com.example.auth.rest;

import com.example.auth.dto.SendCodeRequestDTO;
import com.example.auth.interfaces.EmailService;
import com.example.auth.metrics.ApiMetricsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EmailRestControllerTest {

    @Mock
    private EmailService emailService;

    @Mock
    private ApiMetricsService apiMetrics;

    private EmailRestController controller;

    @BeforeEach
    void setUp() {
        controller = new EmailRestController(emailService, apiMetrics);
    }

    @Test
    void sendCodeDelegatesToEmailServiceAndReturnsMessage() {
        SendCodeRequestDTO request = new SendCodeRequestDTO("ivan@example.com", "123456");

        ResponseEntity<?> response = controller.sendCode(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("Письмо отправлено на ivan@example.com");
        verify(emailService).sendPasswordResetCode("ivan@example.com", "123456");
        verify(apiMetrics).emailSendCodeRequest();
    }
}
