package com.noemmang.yoofinans.portfolio.domain;

// La cartera no existe o no pertenece al usuario que la pide; no se distingue para no revelar su existencia
public class PortfolioNotFoundException extends RuntimeException {

    public PortfolioNotFoundException(Long id) {
        super("Portfolio not found: " + id);
    }
}