package com.taller.pruebas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("CommissionService")
class CommissionServiceTest {

    private static final BigDecimal UNO_POR_CIENTO = new BigDecimal("0.01");
    private static final BigDecimal UNO_PUNTO_CINCO_POR_CIENTO = new BigDecimal("0.015");
    private static final BigDecimal DOS_POR_CIENTO = new BigDecimal("0.02");

    @Mock
    private AuditLogger auditLogger;

    private CommissionService service;

    @BeforeEach
    void setUp() {
        service = new CommissionService(auditLogger);
    }

    @Nested
    @DisplayName("Validación de entrada")
    class ValidacionDeEntrada {

        @Test
        void debeRechazarMontoNegativoJustoDebajoDeCero() {
            // Preparar
            BigDecimal monto = new BigDecimal("-0.01");

            // Ejecutar
            Throwable error = catchThrowable(() -> service.calcularComision(monto));

            // Verificar
            assertThat(error)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Monto negativo no permitido");
            verifyNoInteractions(auditLogger);
        }

        @Test
        void debeRechazarMontoNulo() {
            // Preparar
            BigDecimal monto = null;

            // Ejecutar
            Throwable error = catchThrowable(() -> service.calcularComision(monto));

            // Verificar
            assertThat(error)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Monto requerido");
            verifyNoInteractions(auditLogger);
        }
    }

    @Nested
    @DisplayName("Tramo 1: 0.00 a 1000.00 → 1%")
    class Tramo1 {

        @Test
        void debeCalcularComisionCeroCuandoElMontoEsCero() {
            // Preparar
            BigDecimal monto = new BigDecimal("0.00");

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("0.00"));
            verify(auditLogger).registrarCalculo(monto, UNO_POR_CIENTO, comision);
            verifyNoMoreInteractions(auditLogger);
        }

        @Test
        void debeCalcularUnoPorCientoJustoAntesDelLimiteDeMil() {
            // Preparar
            BigDecimal monto = new BigDecimal("999.99");

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar (999.99 × 0.01 = 9.9999 → 10.00)
            assertThat(comision).isEqualTo(new BigDecimal("10.00"));
            verify(auditLogger).registrarCalculo(monto, UNO_POR_CIENTO, comision);
        }

        @Test
        void debeCalcularUnoPorCientoEnElLimiteExactoDeMil() {
            // Preparar
            BigDecimal monto = new BigDecimal("1000.00");

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("10.00"));
            verify(auditLogger).registrarCalculo(monto, UNO_POR_CIENTO, comision);
        }
    }

    @Nested
    @DisplayName("Tramo 2: > 1000.00 hasta 5000.00 → 1.5%")
    class Tramo2 {

        @Test
        void debeCalcularUnoPuntoCincoPorCientoJustoDespuesDelLimiteDeMil() {
            // Preparar
            BigDecimal monto = new BigDecimal("1000.01");

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar (1000.01 × 0.015 = 15.00015 → 15.00)
            assertThat(comision).isEqualTo(new BigDecimal("15.00"));
            verify(auditLogger).registrarCalculo(monto, UNO_PUNTO_CINCO_POR_CIENTO, comision);
        }

        @Test
        void debeCalcularUnoPuntoCincoPorCientoJustoAntesDelLimiteDeCincoMil() {
            // Preparar
            BigDecimal monto = new BigDecimal("4999.99");

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar (4999.99 × 0.015 = 74.99985 → 75.00)
            assertThat(comision).isEqualTo(new BigDecimal("75.00"));
            verify(auditLogger).registrarCalculo(monto, UNO_PUNTO_CINCO_POR_CIENTO, comision);
        }

        @Test
        void debeCalcularUnoPuntoCincoPorCientoEnElLimiteExactoDeCincoMil() {
            // Preparar
            BigDecimal monto = new BigDecimal("5000.00");

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("75.00"));
            verify(auditLogger).registrarCalculo(monto, UNO_PUNTO_CINCO_POR_CIENTO, comision);
        }
    }

    @Nested
    @DisplayName("Tramo 3: > 5000.00 → 2%")
    class Tramo3 {

        @Test
        void debeCalcularDosPorCientoJustoDespuesDelLimiteDeCincoMil() {
            // Preparar
            BigDecimal monto = new BigDecimal("5000.01");

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar (5000.01 × 0.02 = 100.0002 → 100.00)
            assertThat(comision).isEqualTo(new BigDecimal("100.00"));
            verify(auditLogger).registrarCalculo(monto, DOS_POR_CIENTO, comision);
        }

        @Test
        void debeCalcularDosPorCientoParaMontosAltos() {
            // Preparar
            BigDecimal monto = new BigDecimal("100000.00");

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("2000.00"));
            verify(auditLogger).registrarCalculo(monto, DOS_POR_CIENTO, comision);
        }
    }

    @Nested
    @DisplayName("Redondeo HALF_UP a 2 decimales")
    class RedondeoHalfUp {

        @Test
        void debeRedondearHaciaArribaCuandoElTercerDecimalEsCincoEnTramo1() {
            // Preparar
            BigDecimal monto = new BigDecimal("12.50"); // 12.50 × 0.01 = 0.125

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("0.13"));
        }

        @Test
        void debeRedondearHaciaAbajoCuandoElTercerDecimalEsCuatroEnTramo1() {
            // Preparar
            BigDecimal monto = new BigDecimal("12.40"); // 12.40 × 0.01 = 0.124

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("0.12"));
        }

        @Test
        void debeRedondearHaciaArribaCuandoElTercerDecimalEsCincoEnTramo2() {
            // Preparar
            BigDecimal monto = new BigDecimal("1001.00"); // 1001.00 × 0.015 = 15.015

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("15.02"));
        }

        @Test
        void debeRedondearHaciaAbajoCuandoElTercerDecimalEsCuatroEnTramo2() {
            // Preparar
            BigDecimal monto = new BigDecimal("1002.90"); // 1002.90 × 0.015 = 15.0435

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("15.04"));
        }

        @Test
        void debeRedondearHaciaArribaCuandoElTercerDecimalEsCincoEnTramo3() {
            // Preparar
            BigDecimal monto = new BigDecimal("5000.25"); // 5000.25 × 0.02 = 100.005

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("100.01"));
        }

        @Test
        void debeRedondearHaciaAbajoCuandoElTercerDecimalEsCuatroEnTramo3() {
            // Preparar
            BigDecimal monto = new BigDecimal("5000.20"); // 5000.20 × 0.02 = 100.004

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision).isEqualTo(new BigDecimal("100.00"));
        }

        @Test
        void debeDevolverSiempreEscalaDeDosDecimales() {
            // Preparar
            BigDecimal monto = new BigDecimal("1000"); // sin decimales en la entrada

            // Ejecutar
            BigDecimal comision = service.calcularComision(monto);

            // Verificar
            assertThat(comision.scale()).isEqualTo(2);
            assertThat(comision).isEqualTo(new BigDecimal("10.00"));
        }
    }
}
