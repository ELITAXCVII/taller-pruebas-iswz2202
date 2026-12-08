package com.taller.pruebas.transaction;

import org.junit.jupiter.api.DisplayName;

/**
 * Ejecuta la batería contra H2 en memoria: {@code @DataJpaTest} reemplaza
 * el datasource por una base embebida por defecto.
 */
@DisplayName("TransactionRepository sobre H2 en memoria")
class TransactionRepositoryH2Test extends AbstractTransactionRepositoryTest {
}
