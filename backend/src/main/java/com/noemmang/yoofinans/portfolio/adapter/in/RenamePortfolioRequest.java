package com.noemmang.yoofinans.portfolio.adapter.in;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Cuerpo de PUT /api/portfolios/{id}/name: el nombre nuevo
public record RenamePortfolioRequest(@NotBlank @Size(max = 50) String name) {
}
