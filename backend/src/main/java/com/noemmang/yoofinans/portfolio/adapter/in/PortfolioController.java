package com.noemmang.yoofinans.portfolio.adapter.in;

import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// API REST de carteras; el usuario sale siempre del token, nunca de la petición
@RestController
@RequestMapping("/api/portfolios")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    // POST /api/portfolios: crea una cartera del usuario y devuelve 201; 409 si el nombre está en uso o se llegó al límite
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatePortfolioRequest request) {
        return PortfolioResponse.from(portfolioService.create(userId(jwt), request.name()));
    }

    // GET /api/portfolios: carteras del usuario
    @GetMapping
    public List<PortfolioResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return portfolioService.listFor(userId(jwt)).stream().map(PortfolioResponse::from).toList();
    }

    // GET /api/portfolios/{id}: una cartera del usuario; 404 si no existe o es de otro
    @GetMapping("/{id}")
    public PortfolioResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return PortfolioResponse.from(portfolioService.getFor(userId(jwt), id));
    }

    // DELETE /api/portfolios/{id}: borra la cartera y su historial con 204; 404 si no existe o es de otro
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        portfolioService.delete(userId(jwt), id);
    }

    // PUT /api/portfolios/{id}/name: cambia el nombre; 404 si no es del usuario y 409 si ya lo usa otra cartera suya
    @PutMapping("/{id}/name")
    public PortfolioResponse rename(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                    @Valid @RequestBody RenamePortfolioRequest request) {
        return PortfolioResponse.from(portfolioService.rename(userId(jwt), id, request.name()));
    }

    // PUT /api/portfolios/{id}/fees: sustituye las comisiones de la cartera (valen también para las operaciones ya hechas); 404 si no es del usuario
    @PutMapping("/{id}/fees")
    public PortfolioResponse updateFees(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                        @Valid @RequestBody UpdateFeesRequest request) {
        FeeSchedule fees = new FeeSchedule(request.buyFixed(), request.buyPercent(), request.sellFixed(), request.sellPercent());
        return PortfolioResponse.from(portfolioService.updateFees(userId(jwt), id, fees));
    }

    // Id del usuario autenticado: está en el sub del JWT
    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
