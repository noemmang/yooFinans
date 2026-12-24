package com.noemmang.yoofinans.portfolio.adapter.in;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Cuerpo de POST /api/portfolios: solo el nombre
public record CreatePortfolioRequest(@NotBlank @Size(max = 50) String name) {
}
