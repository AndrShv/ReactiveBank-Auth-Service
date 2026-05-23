package com.example.auth.interfaces;

import java.util.UUID;

public interface GenerateTokenForOAuth2 {
    String generateTokenForOAuth2(UUID userId);

}
