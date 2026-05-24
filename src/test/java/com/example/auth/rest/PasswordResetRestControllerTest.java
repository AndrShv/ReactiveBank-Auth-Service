package com.example.auth.rest;

import com.example.auth.dto.ForgotPasswordDTO;
import com.example.auth.dto.ResetPasswordDTO;
import com.example.auth.interfaces.ResetPassword;
import com.example.auth.interfaces.SendResetToken;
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
class PasswordResetRestControllerTest {

    @Mock
    private SendResetToken sendResetToken;

    @Mock
    private ResetPassword resetPassword;

    @Mock
    private ApiMetricsService apiMetrics;

    private PasswordResetRestController controller;

    @BeforeEach
    void setUp() {
        controller = new PasswordResetRestController(sendResetToken, resetPassword, apiMetrics);
    }

    @Test
    void requestResetTokenDelegatesToUseCaseAndReturnsMessage() {
        ForgotPasswordDTO dto = new ForgotPasswordDTO("ivan@example.com");

        ResponseEntity<?> response = controller.requestResetToken(dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("Код для сброса пароля отправлен на email");
        verify(sendResetToken).sendResetToken("ivan@example.com");
        verify(apiMetrics).passwordResetRequest();
    }

    @Test
    void confirmResetPasswordDelegatesToUseCaseAndReturnsMessage() {
        ResetPasswordDTO dto = new ResetPasswordDTO("123456", "newPassword123");

        ResponseEntity<?> response = controller.confirmResetPassword(dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("Пароль успешно изменён");
        verify(resetPassword).resetPassword("123456", "newPassword123");
        verify(apiMetrics).passwordResetConfirmRequest();
    }
}
