package com.taller.pruebas.payment;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Prueba {@link PaymentGatewayClient} contra un servidor HTTP simulado con WireMock
 * (puerto aleatorio; los stubs se reinician entre tests).
 */
@WireMockTest
class PaymentGatewayWireMockTest {

    private static final String PATH = "/payments/authorize";
    private static final String SOLICITUD_ESPERADA = """
            { "transactionId": "TX-1001", "amount": 150.00, "currency": "USD" }
            """;

    private PaymentGatewayClient client;

    @BeforeEach
    void setUp(WireMockRuntimeInfo wireMock) {
        client = PaymentGatewayClient.create(wireMock.getHttpBaseUrl());
    }

    @Test
    void debeDevolverAutorizacionAprobadaCuandoLaPasarelaRespondeOk() {
        // Preparar
        stubFor(post(urlEqualTo(PATH))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson(SOLICITUD_ESPERADA))
                .willReturn(okJson("""
                        { "authorizationId": "AUTH-123456", "status": "APPROVED" }
                        """)));

        // Ejecutar
        AuthorizationResponse respuesta = client.authorize("TX-1001", new BigDecimal("150.00"), "USD");

        // Verificar
        assertThat(respuesta.authorizationId()).isEqualTo("AUTH-123456");
        assertThat(respuesta.status()).isEqualTo(AuthorizationStatus.APPROVED);
        verify(1, postRequestedFor(urlEqualTo(PATH))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson(SOLICITUD_ESPERADA)));
    }

    @Test
    void debeLanzarPaymentDeclinedExceptionCuandoLaPasarelaRespondeUnprocessableEntity() {
        // Preparar
        stubFor(post(urlEqualTo(PATH))
                .willReturn(respuestaDeError(422)));

        // Ejecutar
        Throwable error = catchThrowable(
                () -> client.authorize("TX-1001", new BigDecimal("150.00"), "USD"));

        // Verificar
        assertThat(error)
                .isInstanceOf(PaymentDeclinedException.class)
                .hasMessage("Fondos insuficientes para completar el pago");
        PaymentDeclinedException rechazo = (PaymentDeclinedException) error;
        assertThat(rechazo.getHttpStatus()).isEqualTo(422);
        assertThat(rechazo.getErrorCode()).isEqualTo("INSUFFICIENT_FUNDS");
        verify(1, postRequestedFor(urlEqualTo(PATH)).withRequestBody(equalToJson(SOLICITUD_ESPERADA)));
    }

    @Test
    void debeLanzarPaymentDeclinedExceptionCuandoLaPasarelaRespondePaymentRequired() {
        // Preparar
        stubFor(post(urlEqualTo(PATH))
                .willReturn(respuestaDeError(402)));

        // Ejecutar
        Throwable error = catchThrowable(
                () -> client.authorize("TX-1001", new BigDecimal("150.00"), "USD"));

        // Verificar
        assertThat(error).isInstanceOf(PaymentDeclinedException.class);
        PaymentDeclinedException rechazo = (PaymentDeclinedException) error;
        assertThat(rechazo.getHttpStatus()).isEqualTo(402);
        assertThat(rechazo.getErrorCode()).isEqualTo("INSUFFICIENT_FUNDS");
    }

    @Test
    void debeLanzarPaymentGatewayExceptionGenericaCuandoLaPasarelaFallaConErrorDeServidor() {
        // Preparar
        stubFor(post(urlEqualTo(PATH))
                .willReturn(aResponse().withStatus(503)));

        // Ejecutar
        Throwable error = catchThrowable(
                () -> client.authorize("TX-1001", new BigDecimal("150.00"), "USD"));

        // Verificar
        assertThat(error)
                .isExactlyInstanceOf(PaymentGatewayException.class)
                .hasMessageContaining("HTTP 503");
        assertThat(((PaymentGatewayException) error).getHttpStatus()).isEqualTo(503);
    }

    private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder respuestaDeError(int status) {
        return aResponse()
                .withStatus(status)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                        { "errorCode": "INSUFFICIENT_FUNDS",
                          "message": "Fondos insuficientes para completar el pago" }
                        """);
    }
}
