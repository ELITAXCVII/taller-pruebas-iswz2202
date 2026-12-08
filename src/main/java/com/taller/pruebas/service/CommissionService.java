package com.taller.pruebas.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

/**
 * Calcula la comisión de un monto según tramos:
 * <ul>
 *   <li>0.00 a 1000.00 (inclusive): 1%</li>
 *   <li>mayor a 1000.00 hasta 5000.00 (inclusive): 1.5%</li>
 *   <li>mayor a 5000.00: 2%</li>
 * </ul>
 * El resultado se redondea a 2 decimales con {@link RoundingMode#HALF_UP}.
 */
@Service
public class CommissionService {

    static final BigDecimal LIMITE_TRAMO_1 = new BigDecimal("1000.00");
    static final BigDecimal LIMITE_TRAMO_2 = new BigDecimal("5000.00");

    static final BigDecimal TASA_TRAMO_1 = new BigDecimal("0.01");
    static final BigDecimal TASA_TRAMO_2 = new BigDecimal("0.015");
    static final BigDecimal TASA_TRAMO_3 = new BigDecimal("0.02");

    private static final int ESCALA = 2;

    private final AuditLogger auditLogger;

    public CommissionService(AuditLogger auditLogger) {
        this.auditLogger = auditLogger;
    }

    public BigDecimal calcularComision(BigDecimal monto) {
        if (monto == null) {
            throw new IllegalArgumentException("Monto requerido");
        }
        if (monto.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Monto negativo no permitido");
        }

        BigDecimal tasa = determinarTasa(monto);
        BigDecimal comision = monto.multiply(tasa).setScale(ESCALA, RoundingMode.HALF_UP);

        auditLogger.registrarCalculo(monto, tasa, comision);
        return comision;
    }

    private BigDecimal determinarTasa(BigDecimal monto) {
        if (monto.compareTo(LIMITE_TRAMO_1) <= 0) {
            return TASA_TRAMO_1;
        }
        if (monto.compareTo(LIMITE_TRAMO_2) <= 0) {
            return TASA_TRAMO_2;
        }
        return TASA_TRAMO_3;
    }
}
