package com.example.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendCodeRequestDTO {

    @Email(message = "Некорректный email")
    @NotBlank(message = "Email обязателен")
    String to;

    @NotBlank(message = "Код обязателен")
    String code;
}
