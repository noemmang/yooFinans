package com.noemmang.yoofinans.trading.adapter.in;

import com.noemmang.yoofinans.trading.domain.TransactionPage;
import java.util.List;

// Respuesta del historial paginado: operaciones de la página, número de página (desde 0) y totales
public record TransactionPageResponse(List<TransactionResponse> items, int page, int totalPages, long totalItems) {

    static TransactionPageResponse from(TransactionPage page) {
        return new TransactionPageResponse(page.items().stream().map(TransactionResponse::from).toList(),
                page.page(), page.totalPages(), page.totalItems());
    }
}
