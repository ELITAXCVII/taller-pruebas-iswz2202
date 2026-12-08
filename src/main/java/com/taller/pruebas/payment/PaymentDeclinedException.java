package com.taller.pruebas.payment;

/**
 * Excepción de negocio: la pasarela rechazó el pago (HTTP 402 o 422),
 * por ejemplo por fondos insuficientes.
 */
public class PaymentDeclinedException extends PaymentGatewayException {

    private final String errorCode;

    public PaymentDeclinedException(int httpStatus, String errorCode, String message) {
        super(message, httpStatus);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
