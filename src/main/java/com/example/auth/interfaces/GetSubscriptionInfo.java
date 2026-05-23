package com.example.auth.interfaces;

import com.example.auth.dto.SubscriptionInfoDTO;

import java.util.UUID;

public interface GetSubscriptionInfo {
    SubscriptionInfoDTO getSubscriptionInfo(UUID userId);
}
