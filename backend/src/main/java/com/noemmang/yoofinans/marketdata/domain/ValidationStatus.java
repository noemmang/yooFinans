package com.noemmang.yoofinans.marketdata.domain;

// Resultado de validar un precio: VALID, o SUSPECT si el salto respecto al día anterior es anormal
public enum ValidationStatus {
    VALID,
    SUSPECT
}
