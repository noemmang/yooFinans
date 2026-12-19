package com.noemmang.yoofinans.portfolio.domain;

// El usuario ya tiene una cartera con ese nombre
public class PortfolioNameAlreadyUsedException extends RuntimeException {

    public PortfolioNameAlreadyUsedException() {
        super("Portfolio name already used");
    }
}