package com.example.auth.rest;


import com.example.auth.dto.SendCodeRequestDTO;
import com.example.auth.interfaces.EmailService;
import com.example.auth.metrics.ApiMetricsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/email")
@RequiredArgsConstructor
public class EmailRestController {

    private final EmailService emailService;
    private final ApiMetricsService apiMetrics;


    @PostMapping("/send-code")
    public ResponseEntity<?> sendCode(@Valid @RequestBody SendCodeRequestDTO request) {
        apiMetrics.emailSendCodeRequest();
        log.info("REST: запрос отправки кода на {}", request.getTo());

        emailService.sendPasswordResetCode(request.getTo(), request.getCode());

        return ResponseEntity.ok("Письмо отправлено на " + request.getTo());
    }
}
