package com.example.auth.services;

import com.example.auth.dto.AuthInfoDTO;
import com.example.auth.dto.SubscriptionInfoDTO;
import com.example.auth.dto.UserLoginDTO;
import com.example.auth.dto.UserRegisterDTO;
import com.example.auth.dto.UserResponseDTO;
import com.example.auth.entity.User;
import com.example.auth.enums.Role;
import com.example.auth.enums.SubscriptionPlan;
import com.example.auth.exceptions.UserAlreadyExistsException;
import com.example.auth.exceptions.UserNotFoundByIDException;
import com.example.auth.mappers.UserMapper;
import com.example.auth.metrics.AuthMetricsService;
import com.example.auth.metrics.PerformanceMetricsService;
import com.example.auth.repository.UserRepository;
import com.example.auth.services.custom.CustomUserDetails;
import com.example.auth.util.JwtUtil;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private UserMapper userMapper;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private Authentication authentication;

    @Mock
    private AuthMetricsService metrics;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        PerformanceMetricsService performanceMetrics = new PerformanceMetricsService(new SimpleMeterRegistry());
        service = new AuthServiceImpl(
                userRepository,
                passwordEncoder,
                jwtUtil,
                userMapper,
                authenticationManager,
                metrics,
                performanceMetrics
        );
    }

    @Test
    void registerCreatesUserWithNormalizedEmailAndDefaultSubscription() {
        UserRegisterDTO dto = UserRegisterDTO.builder()
                .name(" Ivan ")
                .surname(" Petrov ")
                .email(" IVAN@example.COM ")
                .password("password123")
                .role("admin")
                .build();
        User saved = user(UUID.randomUUID(), "ivan@example.com", "Ivan", "Petrov", Role.ADMIN);
        UserResponseDTO expected = UserResponseDTO.builder()
                .id(saved.getId().toString())
                .email(saved.getEmail())
                .name(saved.getName())
                .surname(saved.getSurname())
                .role("ADMIN")
                .build();

        when(userRepository.existsByEmailIgnoreCase("ivan@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(userMapper.toUserResponseDTO(saved, null)).thenReturn(expected);

        UserResponseDTO result = service.register(dto);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User userToSave = captor.getValue();

        assertThat(userToSave.getEmail()).isEqualTo("ivan@example.com");
        assertThat(userToSave.getName()).isEqualTo("Ivan");
        assertThat(userToSave.getSurname()).isEqualTo("Petrov");
        assertThat(userToSave.getPassword()).isEqualTo("encoded");
        assertThat(userToSave.getRole()).isEqualTo(Role.ADMIN);
        assertThat(userToSave.getSubscriptionPlan()).isEqualTo(SubscriptionPlan.FREE);
        assertThat(userToSave.getActive()).isTrue();
        assertThat(result).isSameAs(expected);
        verify(metrics).incrementRegister();
    }

    @Test
    void registerThrowsWhenUserAlreadyExists() {
        UserRegisterDTO dto = UserRegisterDTO.builder()
                .name("Ivan")
                .surname("Petrov")
                .email("ivan@example.com")
                .password("password123")
                .build();

        when(userRepository.existsByEmailIgnoreCase("ivan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(dto))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasMessage("Пользователь уже существует");

        verify(userRepository, never()).save(any());
    }

    @Test
    void loginAuthenticatesUserAndReturnsToken() {
        UUID id = UUID.randomUUID();
        User user = user(id, "ivan@example.com", "Ivan", "Petrov", Role.USER);
        user.setPassword("encoded-password");
        UserResponseDTO expected = UserResponseDTO.builder()
                .id(id.toString())
                .email(user.getEmail())
                .name(user.getName())
                .surname(user.getSurname())
                .role("USER")
                .token("jwt-token")
                .build();

        when(userRepository.findByEmailIgnoreCase("ivan@example.com")).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(new CustomUserDetails(user));
        when(jwtUtil.generateToken(eq(user.getEmail()), eq(user.getId()), eq(java.util.List.of(Role.USER))))
                .thenReturn("jwt-token");
        when(userMapper.toUserResponseDTO(user, "jwt-token")).thenReturn(expected);

        UserResponseDTO result = service.login(new UserLoginDTO(" IVAN@example.COM ", "password123"));

        assertThat(result).isSameAs(expected);
        verify(authenticationManager).authenticate(any());
        verify(metrics).incrementLoginSuccess();
    }

    @Test
    void loginThrowsWhenUserDoesNotExist() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new UserLoginDTO("missing@example.com", "password123")))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Пользователь не найден: missing@example.com");

        verify(authenticationManager, never()).authenticate(any());
        verify(metrics).incrementLoginFailed();
    }

    @Test
    void loginThrowsWhenPasswordIsBlankForOauthUser() {
        User user = user(UUID.randomUUID(), "oauth@example.com", "Oauth", "User", Role.USER);
        user.setPassword("");

        when(userRepository.findByEmailIgnoreCase("oauth@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login(new UserLoginDTO("oauth@example.com", "password123")))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Пользователь зарегистрирован через OAuth2, войдите через Google");

        verify(authenticationManager, never()).authenticate(any());
        verify(metrics).incrementLoginFailed();
    }

    @Test
    void generateTokenForOAuth2ReturnsJwtForExistingUser() {
        UUID id = UUID.randomUUID();
        User user = user(id, "ivan@example.com", "Ivan", "Petrov", Role.MANAGER);

        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken(user.getEmail(), id, java.util.List.of(Role.MANAGER))).thenReturn("oauth-token");

        assertThat(service.generateTokenForOAuth2(id)).isEqualTo("oauth-token");
    }

    @Test
    void generateTokenForOAuth2ThrowsWhenUserMissing() {
        UUID id = UUID.randomUUID();
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generateTokenForOAuth2(id))
                .isInstanceOf(UserNotFoundByIDException.class)
                .hasMessage("User not found: " + id);
    }

    @Test
    void getMeReturnsMappedAuthInfo() {
        UUID id = UUID.randomUUID();
        User user = user(id, "ivan@example.com", "Ivan", "Petrov", Role.USER);
        AuthInfoDTO expected = AuthInfoDTO.builder().id(id).email(user.getEmail()).build();

        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userMapper.toAuthInfoDTO(user)).thenReturn(expected);

        assertThat(service.getMe(id)).isSameAs(expected);
    }

    @Test
    void getMeThrowsWhenUserMissing() {
        UUID id = UUID.randomUUID();
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMe(id))
                .isInstanceOf(UserNotFoundByIDException.class)
                .hasMessage("User not found: " + id);
    }

    @Test
    void getSubscriptionInfoReturnsCurrentSubscriptionState() {
        UUID id = UUID.randomUUID();
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);
        User user = user(id, "ivan@example.com", "Ivan", "Petrov", Role.USER);
        user.setSubscriptionPlan(SubscriptionPlan.PRO);
        user.setSubscriptionExpiresAt(expiresAt);
        user.setActive(false);

        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        SubscriptionInfoDTO result = service.getSubscriptionInfo(id);

        assertThat(result.getSubscriptionPlan()).isEqualTo(SubscriptionPlan.PRO);
        assertThat(result.getSubscriptionExpiresAt()).isEqualTo(expiresAt);
        assertThat(result.getActive()).isFalse();
    }

    private static User user(UUID id, String email, String name, String surname, Role role) {
        return User.builder()
                .id(id)
                .email(email)
                .name(name)
                .surname(surname)
                .password("encoded")
                .role(role)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
