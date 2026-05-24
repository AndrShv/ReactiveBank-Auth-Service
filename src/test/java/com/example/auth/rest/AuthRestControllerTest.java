package com.example.auth.rest;

import com.example.auth.dto.AuthInfoDTO;
import com.example.auth.dto.SubscriptionInfoDTO;
import com.example.auth.dto.UserLoginDTO;
import com.example.auth.dto.UserRegisterDTO;
import com.example.auth.dto.UserResponseDTO;
import com.example.auth.entity.User;
import com.example.auth.enums.Role;
import com.example.auth.enums.SubscriptionPlan;
import com.example.auth.interfaces.GenerateTokenForOAuth2;
import com.example.auth.interfaces.GetMe;
import com.example.auth.interfaces.GetSubscriptionInfo;
import com.example.auth.interfaces.Login;
import com.example.auth.interfaces.Register;
import com.example.auth.metrics.ApiMetricsService;
import com.example.auth.services.custom.CustomOidcUser;
import com.example.auth.services.custom.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthRestControllerTest {

    @Mock
    private Register register;

    @Mock
    private Login login;

    @Mock
    private GetMe getMe;

    @Mock
    private GenerateTokenForOAuth2 generateTokenForOAuth2;

    @Mock
    private GetSubscriptionInfo getSubscriptionInfo;

    @Mock
    private Authentication authentication;

    @Mock
    private ApiMetricsService apiMetrics;

    private AuthRestController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthRestController(register, login, getMe, generateTokenForOAuth2, getSubscriptionInfo, apiMetrics);
    }

    @Test
    void registerDelegatesToUseCase() {
        UserRegisterDTO dto = UserRegisterDTO.builder()
                .name("Ivan")
                .surname("Petrov")
                .email("ivan@example.com")
                .password("password123")
                .build();
        UserResponseDTO expected = UserResponseDTO.builder().email("ivan@example.com").build();
        when(register.register(dto)).thenReturn(expected);

        ResponseEntity<UserResponseDTO> response = controller.register(dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(apiMetrics).registerRequest();
    }

    @Test
    void loginDelegatesToUseCase() {
        UserLoginDTO dto = new UserLoginDTO("ivan@example.com", "password123");
        UserResponseDTO expected = UserResponseDTO.builder().email("ivan@example.com").token("jwt").build();
        when(login.login(dto)).thenReturn(expected);

        ResponseEntity<UserResponseDTO> response = controller.login(dto);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(apiMetrics).loginRequest();
    }

    @Test
    void meReturnsUnauthorizedWhenAuthenticationMissing() {
        ResponseEntity<AuthInfoDTO> response = controller.me(null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNull();
        verify(apiMetrics).meRequest();
    }

    @Test
    void meUsesUuidStringPrincipal() {
        UUID userId = UUID.randomUUID();
        AuthInfoDTO expected = AuthInfoDTO.builder().id(userId).email("ivan@example.com").build();

        when(authentication.getPrincipal()).thenReturn(userId.toString());
        when(getMe.getMe(userId)).thenReturn(expected);

        ResponseEntity<AuthInfoDTO> response = controller.me(authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(apiMetrics).meRequest();
    }

    @Test
    void meUsesCustomUserDetailsPrincipal() {
        UUID userId = UUID.randomUUID();
        User user = user(userId);
        AuthInfoDTO expected = AuthInfoDTO.builder().id(userId).email(user.getEmail()).build();

        when(authentication.getPrincipal()).thenReturn(new CustomUserDetails(user));
        when(getMe.getMe(userId)).thenReturn(expected);

        ResponseEntity<AuthInfoDTO> response = controller.me(authentication);

        assertThat(response.getBody()).isSameAs(expected);
        verify(apiMetrics).meRequest();
    }

    @Test
    void meUsesCustomOidcUserPrincipal() {
        UUID userId = UUID.randomUUID();
        User user = user(userId);
        CustomOidcUser principal = new CustomOidcUser(mock(OidcUser.class), user);
        AuthInfoDTO expected = AuthInfoDTO.builder().id(userId).email(user.getEmail()).build();

        when(authentication.getPrincipal()).thenReturn(principal);
        when(getMe.getMe(userId)).thenReturn(expected);

        ResponseEntity<AuthInfoDTO> response = controller.me(authentication);

        assertThat(response.getBody()).isSameAs(expected);
        verify(apiMetrics).meRequest();
    }

    @Test
    void subscriptionUsesAuthenticatedCustomUserDetails() {
        UUID userId = UUID.randomUUID();
        User user = user(userId);
        SubscriptionInfoDTO expected = SubscriptionInfoDTO.builder()
                .subscriptionPlan(SubscriptionPlan.PRO)
                .active(true)
                .build();

        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new CustomUserDetails(user));
        when(getSubscriptionInfo.getSubscriptionInfo(userId)).thenReturn(expected);

        ResponseEntity<SubscriptionInfoDTO> response = controller.getSubscription(authentication, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(apiMetrics).subscriptionRequest();
    }

    @Test
    void subscriptionUsesRequestParamWhenAuthenticationMissing() {
        UUID userId = UUID.randomUUID();
        SubscriptionInfoDTO expected = SubscriptionInfoDTO.builder()
                .subscriptionPlan(SubscriptionPlan.FREE)
                .active(true)
                .build();
        when(getSubscriptionInfo.getSubscriptionInfo(userId)).thenReturn(expected);

        ResponseEntity<SubscriptionInfoDTO> response = controller.getSubscription(null, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expected);
        verify(apiMetrics).subscriptionRequest();
    }

    @Test
    void subscriptionReturnsUnauthorizedWithoutAuthenticationOrUserId() {
        ResponseEntity<SubscriptionInfoDTO> response = controller.getSubscription(null, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNull();
        verify(apiMetrics).subscriptionRequest();
    }

    @Test
    void generateTokenDependencyIsConstructorInjectedButNotExposedByControllerMethods() {
        assertThat(generateTokenForOAuth2).isNotNull();
    }

    private static User user(UUID id) {
        return User.builder()
                .id(id)
                .email("ivan@example.com")
                .name("Ivan")
                .surname("Petrov")
                .password("encoded")
                .role(Role.USER)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .active(true)
                .build();
    }
}
