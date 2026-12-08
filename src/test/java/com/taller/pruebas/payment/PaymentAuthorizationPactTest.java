package com.taller.pruebas.payment;

import static au.com.dius.pact.consumer.dsl.LambdaDsl.newJsonBody;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Contrato del consumidor {@code PaymentServiceConsumer} con {@code PaymentProvider}.
 * Al ejecutarse genera {@code target/pacts/PaymentServiceConsumer-PaymentProvider.json},
 * que el proveedor debe verificar.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = PaymentAuthorizationPactTest.PROVEEDOR)
class PaymentAuthorizationPactTest {

    static final String CONSUMIDOR = "PaymentServiceConsumer";
    static final String PROVEEDOR = "PaymentProvider";

    private static final Map<String, String> JSON = Map.of("Content-Type", "application/json");

    // ---------------------------------------------------------------- Contratos

    @Pact(consumer = CONSUMIDOR, provider = PROVEEDOR)
    V4Pact autorizacionAprobada(PactDslWithProvider builder) {
        return builder
                .given("la transacción TX-1001 tiene fondos suficientes")
                .uponReceiving("una solicitud de autorización con fondos suficientes")
                    .method("POST")
                    .path("/payments/authorize")
                    .headers(JSON)
                    .body(newJsonBody(o -> o
                            .stringType("transactionId", "TX-1001")
                            .decimalType("amount", new BigDecimal("150.00"))
                            .stringMatcher("currency", "[A-Z]{3}", "USD")).build())
                .willRespondWith()
                    .status(200)
                    .headers(JSON)
                    .body(newJsonBody(o -> o
                            .stringType("authorizationId", "AUTH-123456")
                            .stringValue("status", "APPROVED")).build())
                .toPact(V4Pact.class);
    }

    @Pact(consumer = CONSUMIDOR, provider = PROVEEDOR)
    V4Pact autorizacionRechazadaPorFondosInsuficientes(PactDslWithProvider builder) {
        return builder
                .given("la transacción TX-2002 no tiene fondos suficientes")
                .uponReceiving("una solicitud de autorización sin fondos suficientes")
                    .method("POST")
                    .path("/payments/authorize")
                    .headers(JSON)
                    .body(newJsonBody(o -> o
                            .stringType("transactionId", "TX-2002")
                            .decimalType("amount", new BigDecimal("150.00"))
                            .stringMatcher("currency", "[A-Z]{3}", "USD")).build())
                .willRespondWith()
                    .status(422)
                    .headers(JSON)
                    .body(newJsonBody(o -> o
                            .stringValue("errorCode", "INSUFFICIENT_FUNDS")
                            .stringType("message", "Fondos insuficientes para completar el pago")).build())
                .toPact(V4Pact.class);
    }

    // ---------------------------------------------------------------- Tests

    @Test
    @PactTestFor(pactMethod = "autorizacionAprobada")
    void debeDevolverAutorizacionAprobadaCuandoHayFondosSuficientes(MockServer mockServer) {
        // Preparar
        PaymentGatewayClient client = PaymentGatewayClient.create(mockServer.getUrl());

        // Ejecutar
        AuthorizationResponse respuesta = client.authorize("TX-1001", new BigDecimal("150.00"), "USD");

        // Verificar
        assertThat(respuesta.authorizationId()).isEqualTo("AUTH-123456");
        assertThat(respuesta.status()).isEqualTo(AuthorizationStatus.APPROVED);
    }

    @Test
    @PactTestFor(pactMethod = "autorizacionRechazadaPorFondosInsuficientes")
    void debeLanzarPaymentDeclinedExceptionCuandoNoHayFondosSuficientes(MockServer mockServer) {
        // Preparar
        PaymentGatewayClient client = PaymentGatewayClient.create(mockServer.getUrl());

        // Ejecutar
        Throwable error = catchThrowable(
                () -> client.authorize("TX-2002", new BigDecimal("150.00"), "USD"));

        // Verificar
        assertThat(error).isInstanceOf(PaymentDeclinedException.class);
        PaymentDeclinedException rechazo = (PaymentDeclinedException) error;
        assertThat(rechazo.getHttpStatus()).isEqualTo(422);
        assertThat(rechazo.getErrorCode()).isEqualTo("INSUFFICIENT_FUNDS");
        assertThat(rechazo.getMessage()).isEqualTo("Fondos insuficientes para completar el pago");
    }
}
