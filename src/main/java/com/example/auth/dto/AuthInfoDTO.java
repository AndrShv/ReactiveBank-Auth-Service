package com.example.auth.dto;

import com.example.auth.enums.Role;
import com.example.auth.enums.SubscriptionPlan;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthInfoDTO {
    private UUID id;
    private String name;
    private String surname;
    private String email;
    private Role role;
    private SubscriptionPlan subscriptionPlan;
    private Boolean active;
    private String avatarUrl;
    private Integer voiceRequestsToday;
    private Boolean canUseVoice;
    private LocalDateTime createdAt;
}