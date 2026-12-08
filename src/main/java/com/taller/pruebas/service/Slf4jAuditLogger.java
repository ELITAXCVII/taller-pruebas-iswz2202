package com.taller.pruebas.service;

import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class Slf4jAuditLogger implements AuditLogger {

    private static final Logger LOG = LoggerFactory.getLogger(Slf4jAuditLogger.class);

    @Override
    public void registrarCalculo(BigDecimal monto, BigDecimal tasa, BigDecimal comision) {
        LOG.info("Comisión calculada: monto={}, tasa={}, comision={}", monto, tasa, comision);
    }
}
