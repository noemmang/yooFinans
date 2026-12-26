package com.noemmang.yoofinans.trading.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Convierte las compras consumidas en el fondo de origen en compras del destino, con la misma fecha y coste
public final class TransferredLots {

    private TransferredLots() {
    }

    // Parte de una compra: fecha de adquisición, participaciones, coste y, para fiscalidad, la pérdida aplazada
    public record Portion(LocalDate acquired, BigDecimal shares, BigDecimal cost, BigDecimal blockedShares,
                          BigDecimal deferred) {
    }

    // Reparte las participaciones del destino en proporción a las del origen; el coste total no cambia ni un céntimo
    // La última parte se queda el resto; una parte que no llega a ninguna participación pasa su coste a la siguiente
    public static List<Portion> convert(List<Portion> origin, BigDecimal destinationShares) {
        BigDecimal total = origin.stream().map(Portion::shares).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Portion> result = new ArrayList<>();
        BigDecimal cumulative = BigDecimal.ZERO;
        BigDecimal assigned = BigDecimal.ZERO;
        BigDecimal cost = BigDecimal.ZERO;
        BigDecimal blocked = BigDecimal.ZERO;
        BigDecimal deferred = BigDecimal.ZERO;
        for (int i = 0; i < origin.size(); i++) {
            Portion portion = origin.get(i);
            cumulative = cumulative.add(portion.shares());
            BigDecimal target = i == origin.size() - 1 ? destinationShares
                    : destinationShares.multiply(cumulative).divide(total, Transaction.SHARES_SCALE, RoundingMode.DOWN);
            BigDecimal part = target.subtract(assigned);
            assigned = target;
            cost = cost.add(portion.cost());
            deferred = deferred.add(portion.deferred());
            blocked = blocked.add(part.multiply(portion.blockedShares())
                    .divide(portion.shares(), Transaction.SHARES_SCALE, RoundingMode.UP));
            if (part.signum() > 0) {
                BigDecimal linked = blocked.min(part);
                result.add(new Portion(portion.acquired(), part, cost, linked, deferred));
                cost = BigDecimal.ZERO;
                blocked = BigDecimal.ZERO;
                deferred = BigDecimal.ZERO;
            }
        }
        // Coste que haya quedado sin participaciones propias: se suma a la última parte
        if (cost.signum() > 0 || deferred.signum() > 0) {
            Portion last = result.removeLast();
            BigDecimal allBlocked = deferred.signum() > 0 ? last.shares() : last.blockedShares();
            result.add(new Portion(last.acquired(), last.shares(), last.cost().add(cost), allBlocked,
                    last.deferred().add(deferred)));
        }
        return result;
    }
}
