package de.dhbw.reisedashboard.service;

import java.math.BigDecimal;

/** Budgetstand einer Reise, "verbleibend" wird negativ, wenn das Budget ueberzogen ist. */
public record BudgetStand(BigDecimal budget, BigDecimal ausgegeben, BigDecimal verbleibend) {
}
