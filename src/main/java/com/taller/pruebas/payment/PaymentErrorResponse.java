package com.taller.pruebas.payment;

/** Cuerpo de error de la pasarela (HTTP 402 / 422). */
public record PaymentErrorResponse(String errorCode, String message) {
}
