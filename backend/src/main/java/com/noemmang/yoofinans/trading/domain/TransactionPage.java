package com.noemmang.yoofinans.trading.domain;

import java.util.List;

// Una página del historial: sus operaciones, el número de página (desde 0) y los totales que cumplen el filtro
public record TransactionPage(List<Transaction> items, int page, int totalPages, long totalItems) {
}
