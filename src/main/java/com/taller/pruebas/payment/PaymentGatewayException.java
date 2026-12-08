package com.taller.pruebas.payment;

/** Error técnico o inesperado al comunicarse con la pasarela de pagos. */
public class PaymentGatewayException extends RuntimeException {

    private final int httpStatus;

    public PaymentGatewayException(String message, int httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
