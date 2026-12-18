package com.noemmang.yoofinans.identity.application;

import java.time.Duration;

// Reglas configurables de los refresh tokens: cuánto duran
public record RefreshTokenPolicy(Duration lifetime) {
}