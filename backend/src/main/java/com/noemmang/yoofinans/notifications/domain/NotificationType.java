package com.noemmang.yoofinans.notifications.domain;

// Motivo del aviso: bienvenida, precio que llega o sube del objetivo, precio que llega o baja de él compras de un plan, órdenes de fondos, precio corregido por la fuente y periodos saltados o compra fallida de un plan
public enum NotificationType {
    WELCOME, PRICE_ABOVE, PRICE_BELOW, PLAN_EXECUTED, ORDER_BOUGHT, ORDER_SOLD, ORDER_REJECTED, ORDER_TRANSFERRED,
    PRICE_CORRECTED, PLAN_SKIPPED, PLAN_FAILED
}
