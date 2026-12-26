package com.noemmang.yoofinans.trading.adapter.in;

import com.noemmang.yoofinans.shared.ErrorResponse;
import com.noemmang.yoofinans.trading.domain.AmountTooSmallException;
import com.noemmang.yoofinans.trading.domain.CommissionExceedsProceedsException;
import com.noemmang.yoofinans.trading.domain.CurrencyMismatchException;
import com.noemmang.yoofinans.trading.domain.FundOrderNotFoundException;
import com.noemmang.yoofinans.trading.domain.FundRequiresOrderException;
import com.noemmang.yoofinans.trading.domain.InstrumentNotAFundException;
import com.noemmang.yoofinans.trading.domain.OrderNotCancellableException;
import com.noemmang.yoofinans.trading.domain.InsufficientSharesException;
import com.noemmang.yoofinans.trading.domain.NoPriceAvailableException;
import com.noemmang.yoofinans.trading.domain.PriceNotReliableException;
import com.noemmang.yoofinans.trading.domain.SameFundTransferException;
import com.noemmang.yoofinans.trading.domain.TradeDateBeforeLastTradeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Traduce las excepciones del módulo de operaciones a respuestas HTTP con código de error
@RestControllerAdvice
public class TradingExceptionHandler {

    // Importe demasiado pequeño: 400 con código AMOUNT_TOO_SMALL
    @ExceptionHandler(AmountTooSmallException.class)
    public ResponseEntity<ErrorResponse> handleAmountTooSmall() {
        return error(HttpStatus.BAD_REQUEST, "AMOUNT_TOO_SMALL");
    }

    // Sin precio guardado para esa fecha: 409 con código NO_PRICE_AVAILABLE
    @ExceptionHandler(NoPriceAvailableException.class)
    public ResponseEntity<ErrorResponse> handleNoPrice() {
        return error(HttpStatus.CONFLICT, "NO_PRICE_AVAILABLE");
    }

    // Precio sospechoso: 409 con código PRICE_NOT_RELIABLE
    @ExceptionHandler(PriceNotReliableException.class)
    public ResponseEntity<ErrorResponse> handlePriceNotReliable() {
        return error(HttpStatus.CONFLICT, "PRICE_NOT_RELIABLE");
    }

    // Fecha anterior a la última operación: 409 con código TRADE_DATE_BEFORE_LAST_TRADE
    @ExceptionHandler(TradeDateBeforeLastTradeException.class)
    public ResponseEntity<ErrorResponse> handleDateBeforeLastTrade() {
        return error(HttpStatus.CONFLICT, "TRADE_DATE_BEFORE_LAST_TRADE");
    }

    // Faltan participaciones: 409 con código INSUFFICIENT_SHARES
    @ExceptionHandler(InsufficientSharesException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientShares() {
        return error(HttpStatus.CONFLICT, "INSUFFICIENT_SHARES");
    }

    // Divisa del precio distinta de la de la cartera: 409 con código CURRENCY_MISMATCH
    @ExceptionHandler(CurrencyMismatchException.class)
    public ResponseEntity<ErrorResponse> handleCurrencyMismatch() {
        return error(HttpStatus.CONFLICT, "CURRENCY_MISMATCH");
    }

    // Comisión mayor que lo vendido: 409 con código COMMISSION_EXCEEDS_PROCEEDS
    @ExceptionHandler(CommissionExceedsProceedsException.class)
    public ResponseEntity<ErrorResponse> handleCommissionExceedsProceeds() {
        return error(HttpStatus.CONFLICT, "COMMISSION_EXCEEDS_PROCEEDS");
    }

    // Fondo operado sin fecha: hay que usar las órdenes
    @ExceptionHandler(FundRequiresOrderException.class)
    public ResponseEntity<ErrorResponse> handleFundRequiresOrder() {
        return error(HttpStatus.CONFLICT, "FUND_REQUIRES_ORDER");
    }

    @ExceptionHandler(InstrumentNotAFundException.class)
    public ResponseEntity<ErrorResponse> handleNotAFund() {
        return error(HttpStatus.CONFLICT, "INSTRUMENT_NOT_A_FUND");
    }

    @ExceptionHandler(SameFundTransferException.class)
    public ResponseEntity<ErrorResponse> handleSameFund() {
        return error(HttpStatus.CONFLICT, "SAME_FUND_TRANSFER");
    }

    @ExceptionHandler(FundOrderNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleOrderNotFound() {
        return error(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND");
    }

    @ExceptionHandler(OrderNotCancellableException.class)
    public ResponseEntity<ErrorResponse> handleNotCancellable() {
        return error(HttpStatus.CONFLICT, "ORDER_NOT_CANCELLABLE");
    }

    private static ResponseEntity<ErrorResponse> error(HttpStatus status, String code) {
        return ResponseEntity.status(status).body(new ErrorResponse(code));
    }
}
