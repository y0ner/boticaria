# Brief BT-02 · Dominio: dinero, cupones, carrito, búsqueda y estados

- **Rama:** `feat/bt-02-dominio` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-02-dominio`
- **Rama base:** `chore/fase-0` · **Verificación:** `tool/verificar.sh chore/fase-0`
- **Lee primero:** `AGENTS.md` y la sección «Dominio» de `docs/arquitectura.md` (las firmas son obligatorias).
- **Objetivo:** las reglas del negocio quedan en Java puro y probado, fuera de las pantallas: formato de pesos, cupones, totales del carrito con envío y descuento, búsqueda sin tildes, avance simulado del pedido y estado de las recetas.

## Contexto (por qué)

Hoy esas reglas están repartidas en `data/viewmodel/BoticariaViewModel.java` (`getCartTotal`, `getShippingCost`, `validateCoupon`, filtro de productos) y en los fragmentos, con `double` y `String.format("%.0f")`. Los estados del pedido los escribía Firebase; ahora el pedido avanza solo con el tiempo (es una app de demostración).

No toques el ViewModel ni la UI: en la oleada 2 cada pantalla usará estas clases.

## Archivos permitidos

Todos **nuevos**:

- `app/src/main/java/dev/yoner/boticaria/domain/Money.java`
- `app/src/main/java/dev/yoner/boticaria/domain/Coupons.java`
- `app/src/main/java/dev/yoner/boticaria/domain/TextMatcher.java`
- `app/src/main/java/dev/yoner/boticaria/domain/CartLine.java`
- `app/src/main/java/dev/yoner/boticaria/domain/CartSummary.java`
- `app/src/main/java/dev/yoner/boticaria/domain/CartCalculator.java`
- `app/src/main/java/dev/yoner/boticaria/domain/OrderStage.java`
- `app/src/main/java/dev/yoner/boticaria/domain/OrderStatusSimulator.java`
- `app/src/main/java/dev/yoner/boticaria/domain/PrescriptionState.java`
- `app/src/test/java/dev/yoner/boticaria/domain/MoneyTest.java`
- `app/src/test/java/dev/yoner/boticaria/domain/CouponsTest.java`
- `app/src/test/java/dev/yoner/boticaria/domain/TextMatcherTest.java`
- `app/src/test/java/dev/yoner/boticaria/domain/CartLineTest.java`
- `app/src/test/java/dev/yoner/boticaria/domain/CartCalculatorTest.java`
- `app/src/test/java/dev/yoner/boticaria/domain/OrderStatusSimulatorTest.java`
- `app/src/test/java/dev/yoner/boticaria/domain/PrescriptionStateTest.java`

## Qué hacer

1. Implementa cada clase con **exactamente** las firmas y reglas del contrato. Clases `final` con constructor privado cuando solo tienen métodos estáticos. Ningún `import android.*` ni `dev.yoner.boticaria.data.*`.
2. `Money.format`: arma el texto a mano (agrupando de a tres con `.`), sin `NumberFormat` ni `Locale`, para que no cambie con el idioma del celular. `Long.MIN_VALUE` no hace falta soportarlo.
3. `CartSummary`: constructor package-private; solo lo crea `CartCalculator`. Inmutable.
4. `CartLine`: inmutable, valida en el constructor, `equals`/`hashCode`/`toString`.
5. `TextMatcher.normalize`: `Normalizer.normalize(texto, Normalizer.Form.NFD)`, quita las marcas `\p{M}`, pasa a minúsculas con `Locale.ROOT`, colapsa espacios y recorta.
6. `OrderStatusSimulator`: límites cerrados por la izquierda: en 2:00 exactos ya es `PREPARED`, en 5:00 `ON_THE_WAY` y en 15:00 `DELIVERED`. `minutesToDelivery` redondea hacia arriba los minutos que faltan para los 15:00.
7. Pruebas JUnit 4 (JVM puro), una clase por clase de dominio, con nombres de método en español que digan el caso. Como mínimo:
   - `MoneyTest`: 0, 999, 1000, 12900, 1234567 (`"$ 1.234.567"`), −5000.
   - `CouponsTest`: los 4 códigos con su porcentaje; minúsculas y espacios (`"  salud20 "` → 20); código inexistente, `""` y `null` → 0 y `normalize` null.
   - `TextMatcherTest`: «acetaminofen 500» casa con «Acetaminofén 500 mg»; «PAÑALES» casa con «Pañales etapa 3»; «ibuprofeno 800» no casa con «Ibuprofeno 400 mg»; consulta vacía o null casa con todo.
   - `CartLineTest`: cantidad 0 o negativa y precio negativo lanzan `IllegalArgumentException`; `lineTotal`; `withQuantity` no cambia el original.
   - `CartCalculatorTest`: lista vacía (todo 0, `isEmpty`); 1 y 2 unidades pagan 5.000; 3 unidades envío gratis; el descuento no se aplica al envío; redondeo `AHORRO5` sobre 4.510 → 226; cupón inválido → descuento 0 y `couponCode` null; `requiresPrescription` si alguna línea la pide. Incluye el ejemplo del contrato: Protector solar 38.000 × 1 + Crema dental 7.900 × 2 con `SALUD20` → subtotal 53.800, descuento 10.760, envío 0, total 43.040.
   - `OrderStatusSimulatorTest`: 0, 1:59.999, 2:00, 4:59.999, 5:00, 14:59.999, 15:00 y un `now` anterior a `createdAt`; `minutesToDelivery` en 0 (15), en 14:00.001 (1) y en 15:00 (0); `millisToNextStage` en 0 (120000), en 6:00 (540000) y entregado (−1); `stepNumber` de las cuatro etapas.
   - `PrescriptionStateTest`: las tres salidas y el caso `orderId` con etapa null.

## Criterios de aceptación

- [ ] `grep -rn "import android\|dev.yoner.boticaria.data" app/src/main/java/dev/yoner/boticaria/domain` no devuelve nada.
- [ ] `grep -rn "double\|float" app/src/main/java/dev/yoner/boticaria/domain` solo aparece en el cálculo del redondeo del descuento.
- [ ] Las firmas públicas coinciden con `docs/arquitectura.md` (el jefe las compara una a una).
- [ ] Cada viñeta del paso 7 tiene su prueba.
- [ ] `tool/verificar.sh chore/fase-0` sin fallas.

## Qué se probará en el celular (lo hace el humano)

No aplica todavía (no hay cambios visibles): se verá en la oleada 2 con el carrito y el seguimiento de pedidos.
