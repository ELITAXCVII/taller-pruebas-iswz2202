package com.taller.pruebas.payment;

import java.math.BigDecimal;

/** Cuerpo de {@code POST /payments/authorize}. */
public record AuthorizationRequest(String transactionId, BigDecimal amount, String currency) {
}
