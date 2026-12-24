package com.noemmang.yoofinans.investmentplans.domain;


// El plan no existe o no es de esa cartera
public class PlanNotFoundException extends RuntimeException {

    public PlanNotFoundException() {
        super("Investment plan not found");
    }
}
