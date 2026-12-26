package com.noemmang.yoofinans.trading.adapter.in;

import com.noemmang.yoofinans.trading.application.TradingService;
import com.noemmang.yoofinans.trading.domain.FundRequiresOrderException;
import com.noemmang.yoofinans.trading.domain.Transfer;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// API REST de compras, ventas, historial y posiciones de una cartera; el usuario sale siempre del token, nunca de la petición
@RestController
@RequestMapping("/api/portfolios/{portfolioId}")
public class TradingController {

    private final TradingService tradingService;

    public TradingController(TradingService tradingService) {
        this.tradingService = tradingService;
    }

    // POST .../transactions/buy: compra por importe y devuelve la operación con 201; 404 si la cartera o el instrumento no existen, 409 si falta un precio fiable
    @PostMapping("/transactions/buy")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse buy(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId,
                                   @Valid @RequestBody BuyRequest request) {
        return TransactionResponse.from(tradingService.buy(userId(jwt), portfolioId, request.instrumentId(),
                request.amount(), request.tradeDate()));
    }

    // POST .../transactions/sell: venta por participaciones y devuelve la operación con 201; 409 si no hay participaciones o precio suficientes
    @PostMapping("/transactions/sell")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse sell(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId,
                                    @Valid @RequestBody SellRequest request) {
        Long userId = userId(jwt);
        return TransactionResponse.from(request.percent() == null
                ? tradingService.sell(userId, portfolioId, request.instrumentId(), request.shares(), request.tradeDate())
                : tradingService.sellPercent(userId, portfolioId, request.instrumentId(), request.percent(),
                        request.tradeDate()));
    }

    // GET .../transactions?page=&type=&instrumentId=: página de 10 operaciones, de la más reciente a la más antigua
    @GetMapping("/transactions")
    public TransactionPageResponse transactions(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(required = false) TransactionType type,
                                                @RequestParam(required = false) Long instrumentId) {
        return TransactionPageResponse.from(
                tradingService.listTransactions(userId(jwt), portfolioId, type, instrumentId, page));
    }

    // GET .../holdings: posiciones actuales de la cartera
    @GetMapping("/holdings")
    public List<HoldingResponse> holdings(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId) {
        return tradingService.listHoldings(userId(jwt), portfolioId).stream().map(HoldingResponse::from).toList();
    }

    // Traspaso con fecha entre fondos; devuelve la salida y la entrada
    @PostMapping("/transactions/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    public List<TransactionResponse> transfer(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId,
                                              @Valid @RequestBody TransferRequest request) {
        // Sin fecha el valor liquidativo aún no se conoce: hay que dar una orden
        if (request.tradeDate() == null) {
            throw new FundRequiresOrderException();
        }
        Transfer transfer = tradingService.transfer(userId(jwt), portfolioId, request.fromInstrumentId(),
                request.toInstrumentId(), request.shares(), request.percent(), request.tradeDate());
        return List.of(TransactionResponse.from(transfer.out()), TransactionResponse.from(transfer.in()));
    }

    // Id del usuario autenticado: está en el sub del JWT
    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
