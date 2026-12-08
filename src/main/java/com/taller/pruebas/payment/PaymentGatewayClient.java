package com.taller.pruebas.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

/**
 * Cliente HTTP de la pasarela de pagos ({@code POST /payments/authorize}).
 * <ul>
 *   <li>200: devuelve {@link AuthorizationResponse}.</li>
 *   <li>402 / 422: lanza {@link PaymentDeclinedException} con el {@code errorCode} recibido.</li>
 *   <li>Cualquier otro error HTTP: lanza {@link PaymentGatewayException}.</li>
 * </ul>
 */
public class PaymentGatewayClient {

    static final String AUTHORIZE_PATH = "/payments/authorize";

    private static final int PAYMENT_REQUIRED = 402;
    private static final int UNPROCESSABLE_ENTITY = 422;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public PaymentGatewayClient(RestClient restClient, ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    /** Crea un cliente apuntando a {@code baseUrl}; útil en tests. */
    public static PaymentGatewayClient create(String baseUrl) {
        return new PaymentGatewayClient(RestClient.create(baseUrl), new ObjectMapper());
    }

    public AuthorizationResponse authorize(String transactionId, BigDecimal amount, String currency) {
        AuthorizationRequest request = new AuthorizationRequest(transactionId, amount, currency);

        return restClient.post()
                .uri(AUTHORIZE_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, response) -> manejarError(response))
                .body(AuthorizationResponse.class);
    }

    private void manejarError(ClientHttpResponse response) throws IOException {
        int status = response.getStatusCode().value();
        if (status == PAYMENT_REQUIRED || status == UNPROCESSABLE_ENTITY) {
            PaymentErrorResponse error = leerError(response.getBody());
            throw new PaymentDeclinedException(status, error.errorCode(), error.message());
        }
        throw new PaymentGatewayException(
                "Error inesperado de la pasarela de pagos: HTTP " + status, status);
    }

    private PaymentErrorResponse leerError(InputStream body) throws IOException {
        try (body) {
            return objectMapper.readValue(body, PaymentErrorResponse.class);
        }
    }
}
