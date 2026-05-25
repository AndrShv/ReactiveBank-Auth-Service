package com.example.auth.mappers;

import com.example.auth.dto.AuthInfoDTO;
import com.example.auth.dto.UserResponseDTO;
import com.example.auth.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponseDTO toUserResponseDTO(User user, String token) {
        return UserResponseDTO.builder()
                .id(user.getId().toString())
                .name(user.getName())
                .surname(user.getSurname())
                .email(user.getEmail())
                .role(user.getRole().name())
                .token(token)
                .build();
    }

    public UserResponseDTO toUserResponseDTO(User user) {
        return UserResponseDTO.builder()
                .id(user.getId().toString())
                .name(user.getName())
                .surname(user.getSurname())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }

    public AuthInfoDTO toAuthInfoDTO(User user) {
        return AuthInfoDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .surname(user.getSurname())
                .email(user.getEmail())
                .role(user.getRole())
                .subscriptionPlan(user.getSubscriptionPlan())
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .build();
    }

}
