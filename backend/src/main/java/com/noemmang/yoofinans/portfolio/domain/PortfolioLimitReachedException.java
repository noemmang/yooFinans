package com.noemmang.yoofinans.portfolio.domain;

// El usuario ya tiene el máximo de carteras permitido
public class PortfolioLimitReachedException extends RuntimeException {

    public PortfolioLimitReachedException() {
        super("Portfolio limit reached");
    }
}