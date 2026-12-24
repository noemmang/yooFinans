package com.noemmang.yoofinans.alerts.domain;

// La alerta no existe o es de otro usuario
public class AlertNotFoundException extends RuntimeException {

    public AlertNotFoundException() {
        super("Alert not found");
    }
}
