package com.example.auth.interfaces;

import com.example.auth.dto.UserRegisterDTO;
import com.example.auth.dto.UserResponseDTO;

public interface Register {
    UserResponseDTO register(UserRegisterDTO dto);

}
