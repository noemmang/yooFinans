package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.trading.domain.FundOrder;

// Orden junto con si todavía se puede anular
public record FundOrderView(FundOrder order, boolean cancellable) {
}
