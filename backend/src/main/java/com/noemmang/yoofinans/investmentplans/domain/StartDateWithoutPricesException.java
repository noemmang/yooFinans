package com.noemmang.yoofinans.investmentplans.domain;


// La fecha de inicio es anterior al primer precio guardado del instrumento
public class StartDateWithoutPricesException extends RuntimeException {

    public StartDateWithoutPricesException() {
        super("No prices stored for the start date");
    }
}
