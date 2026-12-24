package com.noemmang.yoofinans.alerts.domain;

// El usuario ya tiene el máximo de alertas
public class AlertLimitReachedException extends RuntimeException {

    public AlertLimitReachedException() {
        super("Alert limit reached");
    }
}
