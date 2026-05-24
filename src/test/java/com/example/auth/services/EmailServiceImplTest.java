package com.example.auth.services;

import com.example.auth.exceptions.EmailSendingExeption;
import com.example.auth.metrics.EmailMetricsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private EmailMetricsService emailMetrics;

    private EmailServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EmailServiceImpl(mailSender, emailMetrics);
    }

    @Test
    void sendPasswordResetCodeSendsEmailAndIncrementsSuccessMetric() {
        service.sendPasswordResetCode("ivan@example.com", "123456");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage message = captor.getValue();

        assertThat(message.getTo()).containsExactly("ivan@example.com");
        assertThat(message.getSubject()).isEqualTo("Password reset");
        assertThat(message.getText()).isEqualTo("Ваш код: 123456");
        verify(emailMetrics).sent();
    }

    @Test
    void sendPasswordResetCodeThrowsDomainExceptionAndIncrementsFailureMetric() {
        RuntimeException smtpError = new RuntimeException("smtp down");
        doThrow(smtpError).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> service.sendPasswordResetCode("ivan@example.com", "123456"))
                .isInstanceOf(EmailSendingExeption.class)
                .hasMessage("Email service unavailable")
                .hasCause(smtpError);

        verify(emailMetrics).failed();
    }

    @Test
    void emailFallbackIncrementsFailureMetricAndThrowsDomainException() {
        RuntimeException cause = new RuntimeException("fallback cause");

        assertThatThrownBy(() -> service.emailFallback("ivan@example.com", "123456", cause))
                .isInstanceOf(EmailSendingExeption.class)
                .hasMessage("Email service unavailable")
                .hasCause(cause);

        verify(emailMetrics).failed();
    }
}
