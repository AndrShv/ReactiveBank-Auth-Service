package com.example.auth.interfaces;

import com.example.auth.dto.UserLoginDTO;
import com.example.auth.dto.UserResponseDTO;

public interface Login {
    UserResponseDTO login(UserLoginDTO dto);

}
