package com.example.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
        //docker exec -it reactive-bank-auth-service-mysql mysql -u root -p
        //ngrok start --all
        //https://chatgpt.com/codex/cloud/settings/analytics?utm_source=chatgpt.com#usage использование codex в %
    }
}
