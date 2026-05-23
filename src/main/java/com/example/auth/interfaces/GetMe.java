package com.example.auth.interfaces;

import com.example.auth.dto.AuthInfoDTO;

import java.util.UUID;

public interface GetMe {
    AuthInfoDTO getMe(UUID userId);

}
