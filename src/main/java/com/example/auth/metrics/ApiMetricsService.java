package com.example.auth.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class ApiMetricsService {

    private final Counter loginRequests;
    private final Counter registerRequests;
    private final Counter meRequests;
    private final Counter subscriptionRequests;
    private final Counter passwordResetRequestRequests;
    private final Counter passwordResetConfirmRequests;
    private final Counter emailSendCodeRequests;

    public ApiMetricsService(MeterRegistry registry) {

        loginRequests = registry.counter("auth.api.login.requests");
        registerRequests = registry.counter("auth.api.register.requests");
        meRequests = registry.counter("auth.api.me.requests");
        subscriptionRequests = registry.counter("auth.api.subscription.requests");
        passwordResetRequestRequests = registry.counter("auth.api.password.reset.request.requests");
        passwordResetConfirmRequests = registry.counter("auth.api.password.reset.confirm.requests");
        emailSendCodeRequests = registry.counter("auth.api.email.send_code.requests");
    }

    public void loginRequest() {
        loginRequests.increment();
    }

    public void registerRequest() {
        registerRequests.increment();
    }

    public void meRequest() {
        meRequests.increment();
    }

    public void subscriptionRequest() {
        subscriptionRequests.increment();
    }

    public void passwordResetRequest() {
        passwordResetRequestRequests.increment();
    }

    public void passwordResetConfirmRequest() {
        passwordResetConfirmRequests.increment();
    }

    public void emailSendCodeRequest() {
        emailSendCodeRequests.increment();
    }
}
