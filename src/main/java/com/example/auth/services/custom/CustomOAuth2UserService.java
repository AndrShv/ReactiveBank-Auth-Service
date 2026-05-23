package com.example.auth.services.custom;

import com.example.auth.entity.User;
import com.example.auth.enums.Role;
import com.example.auth.enums.SubscriptionPlan;
import com.example.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends OidcUserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);
        String email = oidcUser.getEmail();

        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException("Email not found from OAuth2 provider");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        log.info("OAuth2 login: {}", normalizedEmail);

        Optional<User> existingOpt = userRepository.findByEmailIgnoreCase(normalizedEmail);
        User user;

        if (existingOpt.isPresent()) {
            user = existingOpt.get();
            user = updateExisting(user, oidcUser);

        } else {
            user = createNew(normalizedEmail, oidcUser);
        }

        return new CustomOidcUser(oidcUser, user);
    }

    private User updateExisting(User user, OidcUser oidcUser) {
        boolean dirty = false;

        String oauthName = oidcUser.getFullName();
        if (oauthName != null && !oauthName.isBlank()) {
            if (user.getName() == null || user.getName().isBlank()
                    || user.getName().equals(user.getEmail())
                    || user.getName().startsWith("oauth2-")) {
                user.setName(oauthName);;
                dirty = true;
            }
        }



        if (!Boolean.TRUE.equals(user.getActive())) {
            user.setActive(true);
            dirty = true;
        }

        if (dirty) {
            user = userRepository.save(user);
            log.info("User updated from OAuth2: {}", user.getEmail());
        }

        return user;
    }

    private User createNew(String email, OidcUser oidcUser) {
        String oauthName = oidcUser.getFullName();
        String name  = (oauthName != null && !oauthName.isBlank()) ? oauthName : email;

        User newUser = User.builder()
                .email(email)
                .name(name)
                .surname("")
                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                .role(Role.USER)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .active(true)
                .build();

        newUser = userRepository.save(newUser);
        log.info("New user created from OAuth2: {} ({})", newUser.getEmail(), newUser.getId());
        return newUser;
    }
}