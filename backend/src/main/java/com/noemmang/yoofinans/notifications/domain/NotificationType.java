package com.noemmang.yoofinans.notifications.domain;

// Motivo del aviso: bienvenida, precio que llega o sube del objetivo, precio que llega o baja de él y compras de un plan y órdenes de fondos
public enum NotificationType {
    WELCOME, PRICE_ABOVE, PRICE_BELOW, PLAN_EXECUTED, ORDER_BOUGHT, ORDER_SOLD, ORDER_REJECTED, ORDER_TRANSFERRED
}
