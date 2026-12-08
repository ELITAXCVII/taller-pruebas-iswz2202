package com.taller.pruebas.payment;

/** Respuesta HTTP 200 de la pasarela. */
public record AuthorizationResponse(String authorizationId, AuthorizationStatus status) {
}
