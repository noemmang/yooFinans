package com.noemmang.yoofinans.trading.domain;

// Motivo por el que una orden no se ha podido ejecutar; coinciden con los códigos de error de la API
public enum RejectionReason {
    NO_PRICE_AVAILABLE,
    PRICE_NOT_RELIABLE,
    AMOUNT_TOO_SMALL,
    COMMISSION_EXCEEDS_PROCEEDS,
    INSUFFICIENT_SHARES
}
