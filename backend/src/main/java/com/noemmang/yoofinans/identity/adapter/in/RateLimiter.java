package com.noemmang.yoofinans.identity.adapter.in;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

// Contador en memoria por clave y ventana fija; vale porque la API corre con una sola réplica
class RateLimiter {

    // A partir de este tamaño se eliminan las ventanas caducadas para no acumular memoria
    private static final int CLEANUP_SIZE = 10_000;

    private record Window(Instant start, int count) {
    }

    private final Map<String, Window> windows = new HashMap<>();
    private final int limit;
    private final Duration length;

    RateLimiter(int limit, Duration length) {
        this.limit = limit;
        this.length = length;
    }

    // Cuenta un intento de la clave en ese instante y devuelve false si ya había agotado el límite
    synchronized boolean tryAcquire(String key, Instant now) {
        if (windows.size() >= CLEANUP_SIZE) {
            windows.values().removeIf(window -> isExpired(window, now));
        }
        Window window = windows.get(key);
        if (window == null || isExpired(window, now)) {
            window = new Window(now, 0);
        }
        if (window.count() >= limit) {
            return false;
        }
        windows.put(key, new Window(window.start(), window.count() + 1));
        return true;
    }

    private boolean isExpired(Window window, Instant now) {
        return !now.isBefore(window.start().plus(length));
    }
}
