package com.noemmang.yoofinans.shared;

// Cuerpo de error de la API: solo un código; los textos los traduce el frontend
public record ErrorResponse(String code) {
}