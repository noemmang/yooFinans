package com.noemmang.yoofinans.trading.adapter.in;

import com.noemmang.yoofinans.trading.application.FundOrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// API de órdenes de fondos de una cartera; el usuario sale siempre del token
@RestController
@RequestMapping("/api/portfolios/{portfolioId}/orders")
public class FundOrderController {

    private final FundOrderService service;

    public FundOrderController(FundOrderService service) {
        this.service = service;
    }

    record BuyOrder(@NotNull @Positive Long instrumentId,
                    @NotNull @DecimalMin("0.01") @DecimalMax("10000000") @Digits(integer = 8, fraction = 2) BigDecimal amount) {
    }

    @PostMapping("/buy")
    @ResponseStatus(HttpStatus.CREATED)
    public FundOrderResponse buy(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId,
                                 @Valid @RequestBody BuyOrder request) {
        return FundOrderResponse.from(service.placeBuy(userId(jwt), portfolioId, request.instrumentId(), request.amount()));
    }

    // Mismo cuerpo que la venta directa, sin fecha
    @PostMapping("/sell")
    @ResponseStatus(HttpStatus.CREATED)
    public FundOrderResponse sell(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId,
                                  @Valid @RequestBody SellRequest request) {
        return FundOrderResponse.from(service.placeSell(userId(jwt), portfolioId, request.instrumentId(),
                request.shares(), request.percent()));
    }

    // Traspaso como orden pendiente; aquí la fecha no se admite
    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    public FundOrderResponse transfer(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId,
                                      @Valid @RequestBody TransferRequest request) {
        return FundOrderResponse.from(service.placeTransfer(userId(jwt), portfolioId, request.fromInstrumentId(),
                request.toInstrumentId(), request.shares(), request.percent()));
    }

    @GetMapping
    public List<FundOrderResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId) {
        return service.list(userId(jwt), portfolioId).stream().map(FundOrderResponse::from).toList();
    }

    @DeleteMapping("/{orderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId, @PathVariable Long orderId) {
        service.remove(userId(jwt), portfolioId, orderId);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
