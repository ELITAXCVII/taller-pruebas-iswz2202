package com.taller.pruebas.transaction;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

/**
 * Batería común de pruebas de {@link TransactionRepository}. Cada subclase decide
 * contra qué base de datos se ejecuta (H2 en memoria o PostgreSQL real).
 * Cada test corre en una transacción que se revierte al terminar.
 */
@DataJpaTest
abstract class AbstractTransactionRepositoryTest {

    protected static final LocalDateTime INICIO = LocalDateTime.of(2026, 1, 1, 0, 0, 0);
    protected static final LocalDateTime FIN = LocalDateTime.of(2026, 1, 31, 23, 59, 59);

    @Autowired
    private TransactionRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void debeIncluirTransaccionesDentroDelRango() {
        // Preparar
        guardar("TX-DENTRO-1", LocalDateTime.of(2026, 1, 10, 12, 0, 0));
        guardar("TX-DENTRO-2", LocalDateTime.of(2026, 1, 20, 8, 30, 15));

        // Ejecutar
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(INICIO, FIN);

        // Verificar
        assertThat(resultado)
                .extracting(Transaction::getReferenceCode)
                .containsExactly("TX-DENTRO-1", "TX-DENTRO-2");
    }

    @Test
    void debeIncluirTransaccionCreadaExactamenteEnLaFechaDeInicio() {
        // Preparar
        guardar("TX-BORDE-INICIO", INICIO);

        // Ejecutar
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(INICIO, FIN);

        // Verificar
        assertThat(resultado)
                .extracting(Transaction::getReferenceCode)
                .containsExactly("TX-BORDE-INICIO");
    }

    @Test
    void debeIncluirTransaccionCreadaExactamenteEnLaFechaDeFin() {
        // Preparar
        guardar("TX-BORDE-FIN", FIN);

        // Ejecutar
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(INICIO, FIN);

        // Verificar
        assertThat(resultado)
                .extracting(Transaction::getReferenceCode)
                .containsExactly("TX-BORDE-FIN");
    }

    @Test
    void debeExcluirTransaccionCreadaUnSegundoAntesDelInicio() {
        // Preparar
        guardar("TX-ANTES", INICIO.minusSeconds(1));

        // Ejecutar
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(INICIO, FIN);

        // Verificar
        assertThat(resultado).isEmpty();
    }

    @Test
    void debeExcluirTransaccionCreadaUnSegundoDespuesDelFin() {
        // Preparar
        guardar("TX-DESPUES", FIN.plusSeconds(1));

        // Ejecutar
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(INICIO, FIN);

        // Verificar
        assertThat(resultado).isEmpty();
    }

    @Test
    void debeDevolverSoloLasTransaccionesDelRangoCuandoHayDatosMezclados() {
        // Preparar
        guardar("TX-ANTES", INICIO.minusSeconds(1));
        guardar("TX-BORDE-INICIO", INICIO);
        guardar("TX-DENTRO", LocalDateTime.of(2026, 1, 15, 10, 0, 0));
        guardar("TX-BORDE-FIN", FIN);
        guardar("TX-DESPUES", FIN.plusSeconds(1));

        // Ejecutar
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(INICIO, FIN);

        // Verificar
        assertThat(resultado)
                .extracting(Transaction::getReferenceCode)
                .containsExactly("TX-BORDE-INICIO", "TX-DENTRO", "TX-BORDE-FIN");
        assertThat(resultado)
                .allSatisfy(tx -> assertThat(tx.getCreatedAt()).isBetween(INICIO, FIN));
    }

    @Test
    void debeConservarTodosLosCamposAlLeerDesdeLaBaseDeDatos() {
        // Preparar
        LocalDateTime fecha = LocalDateTime.of(2026, 1, 15, 10, 45, 30);
        guardar("TX-CAMPOS", fecha);

        // Ejecutar
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(INICIO, FIN);

        // Verificar
        assertThat(resultado).singleElement().satisfies(tx -> {
            assertThat(tx.getId()).isNotNull();
            assertThat(tx.getReferenceCode()).isEqualTo("TX-CAMPOS");
            assertThat(tx.getAmount()).isEqualByComparingTo("150.75");
            assertThat(tx.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
            assertThat(tx.getCreatedAt()).isEqualTo(fecha);
        });
    }

    @Test
    void debeDevolverListaVaciaCuandoNoHayTransacciones() {
        // Preparar
        // (base de datos sin transacciones)

        // Ejecutar
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(INICIO, FIN);

        // Verificar
        assertThat(resultado).isEmpty();
    }

    /**
     * Persiste la transacción y limpia el contexto de persistencia para que la
     * consulta posterior vaya realmente a la base de datos y no a la caché de JPA.
     */
    private void guardar(String referenceCode, LocalDateTime createdAt) {
        entityManager.persist(new Transaction(
                referenceCode, new BigDecimal("150.75"), TransactionStatus.COMPLETED, createdAt));
        entityManager.flush();
        entityManager.clear();
    }
}
