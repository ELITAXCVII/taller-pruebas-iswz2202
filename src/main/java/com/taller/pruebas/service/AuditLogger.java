package com.taller.pruebas.service;

import java.math.BigDecimal;

/**
 * Registra en auditoría cada cálculo de comisión realizado.
 */
public interface AuditLogger {

    void registrarCalculo(BigDecimal monto, BigDecimal tasa, BigDecimal comision);
}
