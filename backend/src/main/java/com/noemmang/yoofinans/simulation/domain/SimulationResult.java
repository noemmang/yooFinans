package com.noemmang.yoofinans.simulation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

// Resultado común a todos los tipos: un resumen para la tarjeta y bloques con una tabla y un gráfico
public record SimulationResult(Headline headline, List<Block> blocks) {

    public enum Unit { MONEY, PERCENT, MONTHS, AGE, DATE, YESNO }

    // Qué representa el eje horizontal del gráfico
    public enum Axis { AGE, YEAR, LOAN_YEAR }

    // Cifra principal; gain y returnPercent son null si no hay ganancia que enseñar y months si no aplica
    public record Headline(BigDecimal value, BigDecimal gain, BigDecimal returnPercent, Integer months) {
    }

    // Celda vacía (los dos null): no aplica o no se alcanza
    public record Cell(BigDecimal number, LocalDate date) {
    }

    public record Row(String code, Unit unit, List<Cell> cells) {
    }

    // Un valor por año, desde el inicio del eje
    public record Series(String key, List<BigDecimal> values) {
    }

    public record Block(String key, List<String> columns, List<Row> rows, Axis axis, int start, List<Series> series) {
    }

    // Fila de números, uno por columna; el dinero se redondea a céntimos
    static Row row(String code, Unit unit, BigDecimal... values) {
        return new Row(code, unit, Arrays.stream(values)
                .map(v -> new Cell(v != null && unit == Unit.MONEY ? Projection.cents(v) : v, null)).toList());
    }

    static Row dates(String code, LocalDate... values) {
        return new Row(code, Unit.DATE, Arrays.stream(values).map(v -> new Cell(null, v)).toList());
    }

    static BigDecimal of(Integer value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }
}
