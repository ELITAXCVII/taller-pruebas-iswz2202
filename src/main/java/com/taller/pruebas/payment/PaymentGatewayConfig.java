package com.taller.pruebas.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class PaymentGatewayConfig {

    @Bean
    PaymentGatewayClient paymentGatewayClient(
            RestClient.Builder builder,
            ObjectMapper objectMapper,
            @Value("${payment.gateway.base-url:http://localhost:8081}") String baseUrl) {
        return new PaymentGatewayClient(builder.baseUrl(baseUrl).build(), objectMapper);
    }
}
