package com.example.auth.services;

import com.example.auth.entity.User;
import com.example.auth.enums.Role;
import com.example.auth.enums.SubscriptionPlan;
import com.example.auth.exceptions.InvalidTokenException;
import com.example.auth.exceptions.UserNotFoundByEmailException;
import com.example.auth.interfaces.EmailService;
import com.example.auth.metrics.AuthMetricsService;
import com.example.auth.metrics.PerformanceMetricsService;
import com.example.auth.repository.UserRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthMetricsService metrics;

    @Mock
    private EmailService emailService;

    private PasswordResetServiceImpl service;

    @BeforeEach
    void setUp() {
        PerformanceMetricsService performanceMetrics = new PerformanceMetricsService(new SimpleMeterRegistry());
        service = new PasswordResetServiceImpl(userRepository, passwordEncoder, metrics, performanceMetrics, emailService);
    }

    @Test
    void sendResetTokenStoresTokenSendsEmailAndIncrementsMetric() {
        User user = user("ivan@example.com");
        when(userRepository.findByEmail("ivan@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String token = service.sendResetToken("ivan@example.com");

        assertThat(token).matches("\\d{6}");
        assertThat(user.getResetToken()).isEqualTo(token);
        assertThat(user.getResetTokenCreatedAt()).isNotNull();
        verify(userRepository).save(user);
        verify(emailService).sendPasswordResetCode("ivan@example.com", token);
        verify(metrics).incrementResetTokenSent();
    }

    @Test
    void sendResetTokenThrowsWhenEmailMissing() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendResetToken("missing@example.com"))
                .isInstanceOf(UserNotFoundByEmailException.class)
                .hasMessage("User not found");

        verify(userRepository, never()).save(any());
        verify(emailService, never()).sendPasswordResetCode(any(), any());
    }

    @Test
    void resetPasswordUpdatesPasswordAndClearsToken() {
        User user = user("ivan@example.com");
        user.setResetToken("123456");
        user.setResetTokenCreatedAt(LocalDateTime.now());

        when(userRepository.findByResetToken("123456")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newPassword123")).thenReturn("encoded-new-password");

        service.resetPassword("123456", "newPassword123");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getPassword()).isEqualTo("encoded-new-password");
        assertThat(saved.getResetToken()).isNull();
        assertThat(saved.getResetTokenCreatedAt()).isNull();
        verify(metrics).incrementPasswordReset();
    }

    @Test
    void resetPasswordThrowsWhenTokenDoesNotExist() {
        when(userRepository.findByResetToken("bad-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword("bad-token", "newPassword123"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessage("Invalid token");

        verify(userRepository, never()).save(any());
    }

    @Test
    void resetPasswordThrowsWhenTokenExpired() {
        User user = user("ivan@example.com");
        user.setResetToken("123456");
        user.setResetTokenCreatedAt(LocalDateTime.now().minusMinutes(2));

        when(userRepository.findByResetToken("123456")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.resetPassword("123456", "newPassword123"))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessage("Token expired");

        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any());
    }

    private static User user(String email) {
        return User.builder()
                .id(UUID.randomUUID())
                .email(email)
                .name("Ivan")
                .surname("Petrov")
                .password("encoded")
                .role(Role.USER)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .active(true)
                .build();
    }
}
