# Taller de Pruebas de Software — ISWZ2202

Proyecto Spring Boot 3.3.5 (Java 21, Maven) con tres ejercicios de pruebas:

| Ejercicio | Tema | Clases principales |
|---|---|---|
| A | Pruebas unitarias + mutación (PIT) | `CommissionService`, `CommissionServiceTest` |
| B | Integración con base de datos (H2 y PostgreSQL con Testcontainers) | `Transaction`, `TransactionRepository`, `AbstractTransactionRepositoryTest` |
| C | Contratos (Pact) y simulación HTTP (WireMock) | `PaymentGatewayClient`, `PaymentAuthorizationPactTest`, `PaymentGatewayWireMockTest` |

---

## 1. Requisitos previos y comando único de ejecución

### Requisitos

| Herramienta | Versión usada | Para qué |
|---|---|---|
| **Java (JDK)** | 21 (también compila con 17 si se cambia `java.version` en el `pom.xml`) | Compilar y ejecutar |
| **Maven** | 3.9.x | Construcción, dependencias, Surefire y PIT |
| **Docker Desktop** (en ejecución) | Docker Engine 29.x probado | Testcontainers levanta `postgres:16-alpine` en el Ejercicio B |

> Docker Desktop debe estar **abierto y activo** antes de ejecutar las pruebas. Si no lo está,
> `TransactionRepositoryPostgresTest` falla al no poder crear el contenedor.
> La primera ejecución descarga las imágenes `postgres:16-alpine` y `testcontainers/ryuk`.

### Comando único

```bash
mvn clean test org.pitest:pitest-maven:mutationCoverage
```

Este comando, en una sola ejecución:

1. Limpia `target/` y compila el proyecto.
2. Ejecuta **todas** las pruebas con Surefire:
   - Unitarias con JUnit 5 + Mockito + AssertJ (Ejercicio A).
   - Integración JPA contra **H2 en memoria** y contra **PostgreSQL real** con Testcontainers (Ejercicio B).
   - Contrato de consumidor con **Pact** y simulación HTTP con **WireMock** (Ejercicio C).
3. Ejecuta el análisis de mutación de **PIT** sobre el paquete `com.taller.pruebas.service`.

Resultado obtenido (≈ 55 s con las imágenes de Docker ya descargadas):

```
Tests run: 39, Failures: 0, Errors: 0, Skipped: 0
>> Line Coverage (for mutated classes only): 21/21 (100%)
>> Generated 16 mutations Killed 16 (100%)
>> Mutations with no coverage 0. Test strength 100%
BUILD SUCCESS
```

Desglose de las 39 pruebas (según `target/surefire-reports/`):

| Clase de prueba | Tipo | Tests |
|---|---|---|
| `CommissionServiceTest` (5 grupos `@Nested`) | Unitarias (Ejercicio A) | 17 |
| `TransactionRepositoryH2Test` | Integración H2 (Ejercicio B) | 8 |
| `TransactionRepositoryPostgresTest` | Integración PostgreSQL + Testcontainers (Ejercicio B) | 8 |
| `PaymentAuthorizationPactTest` | Contrato de consumidor Pact (Ejercicio C) | 2 |
| `PaymentGatewayWireMockTest` | Simulación HTTP con WireMock (Ejercicio C) | 4 |
| **Total** | | **39** |

### Dónde quedan los resultados

| Artefacto | Ruta |
|---|---|
| Reportes de pruebas (Surefire) | `target/surefire-reports/` |
| Reporte de mutación (HTML y XML) | `target/pit-reports/index.html`, `target/pit-reports/mutations.xml` |
| Contrato Pact generado | `target/pacts/PaymentServiceConsumer-PaymentProvider.json` |

---

## 2. Ejercicio A — Pruebas unitarias y análisis de mutación (PIT)

### Estructura de las pruebas

Cada test de `CommissionServiceTest` sigue el patrón **preparar / ejecutar / verificar**, marcado con
comentarios explícitos:

```java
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
```

Los tests se agrupan con `@Nested` por comportamiento: `ValidacionDeEntrada` (2), `Tramo1` (3),
`Tramo2` (3), `Tramo3` (2) y `RedondeoHalfUp` (7). El `AuditLogger` es un mock de Mockito, de modo que
el servicio se prueba aislado y se verifica la interacción con el registro de auditoría.

### Regla de negocio

`CommissionService.calcularComision(BigDecimal monto)`:

| Condición | Resultado |
|---|---|
| `monto == null` | `IllegalArgumentException("Monto requerido")` |
| `monto < 0` | `IllegalArgumentException("Monto negativo no permitido")` |
| `0.00 ≤ monto ≤ 1000.00` | 1 % |
| `1000.00 < monto ≤ 5000.00` | 1.5 % |
| `monto > 5000.00` | 2 % |

El resultado se redondea con `RoundingMode.HALF_UP` a 2 decimales. Cada cálculo se registra en un
`AuditLogger` inyectado, que en los tests es un mock de Mockito para verificar la interacción.

### Configuración de PIT

- Plugin `pitest-maven` 1.17.0 + `pitest-junit5-plugin` 1.2.1.
- `targetClasses` y `targetTests`: `com.taller.pruebas.service.*`.
- Grupo de mutadores **`STRONGER`**, más exigente que el grupo por defecto (`DEFAULTS`).

### Resultados

| Métrica | Valor |
|---|---|
| Mutantes generados | **16** |
| Mutantes muertos | **16 (100 %)** |
| Mutantes vivos | **0** |
| Sin cobertura | 0 |
| Cobertura de líneas (clases mutadas) | 21/21 (100 %) |

Desglose por mutador (salida de consola de PIT 1.17.0):

| Mutador | Generados | Muertos |
|---|---|---|
| `ConditionalsBoundaryMutator` | 3 | 3 |
| `RemoveConditionalMutator_ORDER_IF` | 3 | 3 |
| `RemoveConditionalMutator_ORDER_ELSE` | 3 | 3 |
| `RemoveConditionalMutator_EQUAL_IF` | 1 | 1 |
| `RemoveConditionalMutator_EQUAL_ELSE` | 1 | 1 |
| `VoidMethodCallMutator` | 1 | 1 |
| `NullReturnValsMutator` | 4 | 4 |
| **Total** | **16** | **16** |

PIT ejecutó 42 pruebas sobre los mutantes (2,62 por mutante).

Como comprobación adicional se ejecutó PIT con **todos** los mutadores
(`-Dmutators=ALL`): **35 generados, 35 muertos (100 %)**.

Los casos borde se diseñaron **antes** de ejecutar PIT. Por eso la primera ejecución ya terminó
sin mutantes vivos y no hubo que añadir tests después. La tabla muestra qué test elimina
cada mutante relevante:

| Línea / código | Mutante | Test que lo mata |
|---|---|---|
| `monto < 0` | `<` → `<=` (límite) | `debeCalcularComisionCeroCuandoElMontoEsCero` (0.00 lanzaría excepción) |
| `monto < 0` | condición eliminada (siempre `false`) | `debeRechazarMontoNegativoJustoDebajoDeCero` (-0.01) |
| `monto <= 1000.00` | `<=` → `<` (límite) | `debeDevolverSiempreEscalaDeDosDecimales` y `debeCalcularUnoPorCientoEnElLimiteExactoDeMil` (1000 daría 15.00 en vez de 10.00) |
| `monto <= 5000.00` | `<=` → `<` (límite) | `debeCalcularUnoPuntoCincoPorCientoEnElLimiteExactoDeCincoMil` (5000 daría 100.00 en vez de 75.00) |
| `monto == null` | condición eliminada | `debeRechazarMontoNulo` |
| `auditLogger.registrarCalculo(...)` | llamada eliminada | Cualquier test con `verify(auditLogger).registrarCalculo(...)` |
| `return comision` / `return tasa` | devuelve `null` | Aserciones sobre el valor devuelto |

### Casos borde y de redondeo cubiertos

**Bordes de cada tramo:**

| Monto | Tramo esperado | Comisión |
|---|---|---|
| -0.01 | excepción | — |
| 0.00 | 1 % | 0.00 |
| 999.99 | 1 % | 10.00 |
| 1000.00 (límite exacto) | 1 % | 10.00 |
| 1000.01 | 1.5 % | 15.00 |
| 4999.99 | 1.5 % | 75.00 |
| 5000.00 (límite exacto) | 1.5 % | 75.00 |
| 5000.01 | 2 % | 100.00 |

**Redondeo `HALF_UP`** (un caso que sube y uno que baja en cada tramo):

| Monto | Producto exacto | Resultado | Comportamiento |
|---|---|---|---|
| 12.50 | 0.125 | 0.13 | 3.er decimal = 5 → sube |
| 12.40 | 0.124 | 0.12 | 3.er decimal = 4 → baja |
| 1001.00 | 15.015 | 15.02 | sube |
| 1002.90 | 15.0435 | 15.04 | baja |
| 5000.25 | 100.005 | 100.01 | sube |
| 5000.20 | 100.004 | 100.00 | baja |

Además, `debeDevolverSiempreEscalaDeDosDecimales` comprueba que una entrada sin decimales (`1000`)
produce un resultado con escala 2 (`10.00`).

> Nota: PIT no genera mutantes en `Slf4jAuditLogger` porque, por defecto, ignora las llamadas a
> librerías de logging (`org.slf4j`).

---

## 3. Ejercicio B — H2 vs PostgreSQL (Testcontainers)

### Diseño

- `AbstractTransactionRepositoryTest` (`@DataJpaTest`) contiene la batería completa de 8 tests sobre
  `findByCreatedAtBetweenOrderByCreatedAtAsc(start, end)`: dentro del rango, borde exacto en `start`,
  borde exacto en `end`, un segundo antes de `start`, un segundo después de `end`, datos mezclados,
  persistencia de todos los campos y base vacía.
- `TransactionRepositoryH2Test` hereda la batería y usa la base embebida H2 que `@DataJpaTest` configura por defecto.
- `TransactionRepositoryPostgresTest` hereda la misma batería y usa:
  `@Testcontainers`, `@Container PostgreSQLContainer<>("postgres:16-alpine")`,
  `@AutoConfigureTestDatabase(replace = Replace.NONE)` y `@ServiceConnection`, que pasa a Spring la URL y las credenciales del contenedor.
- Cada test persiste los datos, ejecuta `flush()` y `clear()` sobre el `EntityManager` y solo entonces
  consulta. Así la consulta llega realmente al motor SQL y no se resuelve en la caché de JPA.

Las dos suites pasan en verde: 8/8 en H2 y 8/8 en PostgreSQL.

### Diferencias técnicas relevantes

#### 1. Precisión de `TIMESTAMP` y comparaciones con `BETWEEN`

- `LocalDateTime` en Java admite **nanosegundos** (9 dígitos). PostgreSQL guarda `timestamp` con
  precisión máxima de **microsegundos** (6 dígitos) y **redondea** el resto. H2 2.x usa por defecto
  `TIMESTAMP(6)`, pero puede comportarse distinto en otros modos o configuraciones.
- Consecuencia: si un test guarda `LocalDateTime.now()` (con nanosegundos) y luego busca con
  `BETWEEN start AND end` usando ese mismo valor como `end`, el valor guardado puede quedar redondeado
  **por encima** de `end` y el registro desaparece del resultado. Ese test pasa en un motor y falla en otro.
- `BETWEEN` es **inclusivo en ambos extremos** en los dos motores. Los tests lo comprueban con registros
  exactamente en `start` y en `end`.
- **Mitigación aplicada:** los tests usan fechas fijas en segundos exactos (`2026-01-01T00:00:00`,
  `2026-01-31T23:59:59`), los registros fuera de rango están a ±1 segundo y
  `debeConservarTodosLosCamposAlLeerDesdeLaBaseDeDatos` comprueba que la fecha leída es igual a la guardada.
- Cuidado con el límite superior: `BETWEEN '...-01-01' AND '...-01-31T23:59:59'` **excluye**
  `23:59:59.500`. Para rangos de días completos conviene `>= inicio AND < inicioDelDíaSiguiente`.

#### 2. Dialecto SQL y DDL generado

Hibernate generó DDL distinto para la misma entidad (observado en el log de las pruebas):

| Columna | H2 | PostgreSQL |
|---|---|---|
| `status` (`@Enumerated(STRING)`) | `enum ('COMPLETED','FAILED','PENDING')` | `varchar(20) check (status in (...))` |
| `id` | `bigint generated by default as identity` | `bigint generated by default as identity` |
| `created_at` | `timestamp(6)` | `timestamp(6)` |

Otros puntos de dialecto:
- `TRANSACTION` es palabra clave en varios motores, por eso la tabla se llama `transactions`.
- Funciones de fecha (`DATE_TRUNC`, `NOW()`, intervalos), `ILIKE`, `jsonb` o `ON CONFLICT` son propias de PostgreSQL.
  Una `@Query(nativeQuery = true)` que las use puede pasar en Postgres y fallar en H2, o al revés.
- H2 tiene "modos de compatibilidad" (`MODE=PostgreSQL`), pero solo **imitan** parte de la sintaxis.
  No convierten H2 en Postgres.

#### 3. Restricciones estrictas de tipos

- PostgreSQL es **estricto con los tipos**: no convierte implícitamente `varchar` a número ni a fecha
  en comparaciones (`operator does not exist: character varying = integer`), y rechaza valores que
  exceden `numeric(19,2)` o `varchar(n)`.
- H2 es más **permisivo** con las conversiones implícitas, así que algunos errores solo aparecen en producción.
- Las restricciones (`NOT NULL`, `UNIQUE` en `reference_code`, `CHECK` del enum) se crean en ambos,
  pero los mensajes y códigos de error (`SQLState`) difieren. Un manejo de errores basado en el mensaje
  no es portable.

#### 4. Comportamiento transaccional

- `@DataJpaTest` envuelve cada test en una transacción que se **revierte** al final, en ambos motores.
  Por eso los tests no se contaminan entre sí aunque el contenedor de Postgres se reutilice.
- En PostgreSQL, si una sentencia falla dentro de una transacción (p. ej. violación de `UNIQUE`), la
  transacción queda **abortada**. Cualquier sentencia posterior falla con
  `current transaction is aborted, commands ignored until end of transaction block` hasta hacer
  `ROLLBACK`. H2 permite seguir ejecutando sentencias, así que un test que "se recupera" de un
  error dentro de la misma transacción puede pasar en H2 y fallar en Postgres.
- Los niveles de aislamiento y el bloqueo también difieren: Postgres usa MVCC con `READ COMMITTED`
  por defecto, y H2 usa su propio motor MVStore. Las pruebas de concurrencia solo son fiables contra el motor real.

#### 5. Hallazgo de infraestructura

La primera ejecución contra Postgres falló con
`client version 1.32 is too old. Minimum supported API version is 1.40`.
Testcontainers 1.19.8, la versión que trae Spring Boot 3.3.5, no es compatible con Docker Engine 29.
Se fijó `testcontainers.version = 1.21.4` en el `pom.xml`. Este tipo de problema solo aparece al
probar contra infraestructura real.

**Conclusión:** H2 es rápido (≈ 4 s) y sirve para retroalimentación inmediata, pero solo PostgreSQL
real (≈ 4 s más el arranque del contenedor) garantiza que el dialecto, los tipos, la precisión
temporal y la semántica transaccional coinciden con producción. Por eso la misma batería se ejecuta
contra ambos motores.

---

## 4. Ejercicio C — Verificación del proveedor en Pact

### Lo que produce el consumidor

`PaymentAuthorizationPactTest` (consumidor `PaymentServiceConsumer`) genera
`target/pacts/PaymentServiceConsumer-PaymentProvider.json` (especificación Pact V4) con dos interacciones:

| Estado del proveedor (`providerState`) | Petición | Respuesta esperada |
|---|---|---|
| `la transacción TX-1001 tiene fondos suficientes` | `POST /payments/authorize` | `200` `{ "authorizationId": <string>, "status": "APPROVED" }` |
| `la transacción TX-2002 no tiene fondos suficientes` | `POST /payments/authorize` | `422` `{ "errorCode": "INSUFFICIENT_FUNDS", "message": <string> }` |

El contrato usa **matchers por tipo** (`stringType`, `decimalType`, `stringMatcher("[A-Z]{3}")`) en vez de
valores literales. Así el proveedor puede responder con otros IDs o mensajes sin romper el contrato.
Solo `status` y `errorCode` se exigen con valor exacto, porque el consumidor toma decisiones con ellos.

`PaymentGatewayWireMockTest` complementa el contrato: prueba el manejo del cliente ante 200, 422, 402 y
503 con un servidor HTTP simulado, sin depender del proveedor.

### Paso a paso para el equipo proveedor (`PaymentProvider`)

**Paso 1 — Obtener el contrato.** Hay dos opciones:

- **Archivo:** copiar el JSON a `src/test/resources/pacts/` del proyecto proveedor.
- **Pact Broker (recomendado):** el consumidor lo publica desde su CI:

  ```xml
  <!-- pom.xml del consumidor -->
  <plugin>
    <groupId>au.com.dius.pact.provider</groupId>
    <artifactId>maven</artifactId>
    <version>4.6.14</version>
    <configuration>
      <pactBrokerUrl>${env.PACT_BROKER_URL}</pactBrokerUrl>
      <projectVersion>${env.GIT_SHA}</projectVersion>
    </configuration>
  </plugin>
  ```

  ```bash
  mvn test pact:publish    # genera target/pacts/*.json y los sube al Broker
  ```

**Paso 2 — Añadir la dependencia de verificación** en el proyecto proveedor:

```xml
<dependency>
  <groupId>au.com.dius.pact.provider</groupId>
  <artifactId>junit5spring</artifactId>
  <version>4.6.14</version>
  <scope>test</scope>
</dependency>
```

**Paso 3 — Crear la clase de verificación** que levanta el controlador **real** y reproduce cada
interacción del contrato contra él:

```java
@Provider("PaymentProvider")                       // debe coincidir con el nombre del contrato
@PactFolder("pacts")                               // o bien: @PactBroker(url = "${PACT_BROKER_URL}")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaymentProviderPactVerificationTest {

    @LocalServerPort
    int port;

    @MockBean                                      // se aísla la dependencia externa (banco/saldo)
    AccountBalanceService balanceService;

    @BeforeEach
    void configurarObjetivo(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("localhost", port));
    }

    @TestTemplate
    @ExtendWith(PactVerificationSpringProvider.class)
    void verificarInteraccion(PactVerificationContext context) {
        context.verifyInteraction();               // un test por cada interacción del contrato
    }

    // ---- Estados: preparan los datos que cada interacción da por supuestos ----

    @State("la transacción TX-1001 tiene fondos suficientes")
    void conFondosSuficientes() {
        when(balanceService.tieneFondos(anyString(), any())).thenReturn(true);
    }

    @State("la transacción TX-2002 no tiene fondos suficientes")
    void sinFondosSuficientes() {
        when(balanceService.tieneFondos(anyString(), any())).thenReturn(false);
    }
}
```

**Paso 4 — Ejecutar** con `mvn test` en el proyecto proveedor. Para cada interacción, Pact:

1. Llama al método `@State` cuyo nombre coincide **textualmente** con el `providerState`.
2. Envía la petición grabada (`POST /payments/authorize` con el cuerpo de ejemplo) al controlador real.
3. Compara la respuesta real con la esperada aplicando los matchers: código HTTP, cabeceras y cuerpo.
   Si el proveedor devuelve `402` en vez de `422`, renombra `errorCode` o cambia `status` a
   `"AUTHORIZED"`, la verificación **falla** antes de llegar a producción.

**Paso 5 — Publicar el resultado y proteger el despliegue** (con Broker):

```bash
mvn test -Dpact.verifier.publishResults=true -Dpact.provider.version=$GIT_SHA
pact-broker can-i-deploy --pacticipant PaymentProvider --version $GIT_SHA --to-environment produccion
```

`can-i-deploy` bloquea el despliegue del proveedor si rompe el contrato de algún consumidor que ya está en producción.

> **`@PactVerifyProvider` vs `@State`:** `@PactVerifyProvider("descripción")` se usa para contratos de
> **mensajería asíncrona** (Kafka, RabbitMQ): el método devuelve el mensaje que el proveedor
> publicaría. Para un contrato **HTTP** como `POST /payments/authorize` se usan
> `@TestTemplate` + `PactVerificationContext.verifyInteraction()`, y los `@State` preparan los datos.

---

## 5. Evidencias de ejecución

Capturas de la ejecución del comando único, guardadas en `evidencias/`:

**Pruebas en verde.** Final de la ejecución: estadísticas de PIT y `BUILD SUCCESS` (todas las pruebas pasaron).

![Pruebas en verde](evidencias/captura1-tests.png)

**Informe de PIT.** `target/pit-reports/index.html`: 21/21 líneas cubiertas, 16/16 mutantes muertos, fuerza de prueba 100 %.

![Informe de PIT](evidencias/captura2-pit.png)

**Contrato Pact.** `target/pacts/PaymentServiceConsumer-PaymentProvider.json` generado por el consumidor.

![Contrato Pact](evidencias/captura3-pact.png)

Capturas complementarias con el desglose de mutantes por mutador:

![Desglose de mutadores de PIT (1/2)](evidencias/captura4-pit-mutadores-1.png)
![Desglose de mutadores de PIT (2/2)](evidencias/captura5-pit-mutadores-2.png)

---

## 6. Declaración de uso de inteligencia artificial

En este trabajo se usó **Claude Code** (asistente de programación de Anthropic) como herramienta
principal, con asistencia de **Gemini** (Google) en la planificación inicial del taller. La IA se usó para:

- Generar la **estructura base** del proyecto Spring Boot: `pom.xml` con las dependencias del taller,
  paquetes, entidades, repositorio, servicio y cliente HTTP.
- Proponer y redactar los **casos de prueba iniciales** de los tres ejercicios, con la estructura
  `// Preparar`, `// Ejecutar`, `// Verificar` y nombres descriptivos del comportamiento.
- Preparar las **configuraciones** de PIT (`pitest-maven` + `pitest-junit5-plugin`, mutadores `STRONGER`),
  Testcontainers (`PostgreSQLContainer` + `@ServiceConnection`), Pact (consumidor JUnit 5, especificación V4)
  y WireMock.
- Ejecutar las pruebas, interpretar los reportes (Surefire, PIT, Pact), diagnosticar fallos y redactar este documento.

Todo lo generado se revisó, ejecutó y ajustó con criterio propio. En particular:

1. **Valores límite de cada tramo y redondeo `HALF_UP`.** Se verificó a mano que la regla usa `<=` en
   1000.00 y 5000.00 ("hasta ... inclusive") y que existen tests en el valor exacto del límite, un centavo
   antes y un centavo después (-0.01, 0.00, 999.99, 1000.00, 1000.01, 4999.99, 5000.00, 5000.01). Son los
   que matan los mutantes de borde (`<=` → `<`). También se recalculó a mano cada producto de redondeo
   (p. ej. 1001.00 × 0.015 = 15.015 → 15.02; 1002.90 × 0.015 = 15.0435 → 15.04).
2. **Precisión de fechas en las consultas de rango.** Para evitar falsos positivos entre H2 y PostgreSQL
   se usaron fechas fijas en segundos exactos en vez de `LocalDateTime.now()` (cuyos nanosegundos
   PostgreSQL redondea a microsegundos), registros fuera de rango a ±1 segundo de los extremos del
   `BETWEEN`, y `flush()` + `clear()` para que la consulta llegue al motor SQL y no a la caché de JPA. Se
   comprobó además que la fecha leída es igual a la guardada. También se diagnosticó y corrigió la
   incompatibilidad de Testcontainers 1.19.8 con Docker Engine 29 (actualización a 1.21.4).
3. **Matchers y códigos HTTP del contrato Pact.** Se validó que las dos interacciones reflejan el
   comportamiento real de `PaymentGatewayClient`: **200** con `status = "APPROVED"` para la autorización
   y **422** con `errorCode = "INSUFFICIENT_FUNDS"` para fondos insuficientes (que el cliente traduce a
   `PaymentDeclinedException`). Se reemplazaron los valores literales por matchers de tipo
   (`stringType`, `decimalType`, `stringMatcher("[A-Z]{3}")`), dejando con valor exacto solo `status` y
   `errorCode`, de los que depende la lógica del consumidor. WireMock cubre además los casos 402 y 503
   que no forman parte del contrato.

La responsabilidad sobre el contenido, la corrección y la comprensión del código entregado es de los autores del trabajo.
