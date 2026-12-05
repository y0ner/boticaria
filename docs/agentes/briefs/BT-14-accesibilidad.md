# Brief BT-14 · Accesibilidad, plurales y advertencias de lint en las vistas

- **Rama:** `feat/bt-14-accesibilidad` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-14-accesibilidad`
- **Rama base:** `chore/oleada-3` · **Verificación:** `tool/verificar.sh chore/oleada-3`
- **Lee primero:** `AGENTS.md`, `docs/diseno.md` (reglas de accesibilidad: 48 dp, contraste, `contentDescription`) y `docs/arquitectura.md` (sección «Interfaz»).
- **Objetivo:** que TalkBack lea bien cada pantalla, que todo lo tocable mida al menos 48 dp, que los plurales en español estén completos y que lint quede sin advertencias en los layouts y textos.

## Contexto (por qué)

Las 7 pantallas se hicieron en paralelo (oleada 2). `./gradlew lintDebug` sobre `chore/oleada-3` reporta en vistas y textos:

- `Overdraw` (8): la raíz de `activity_auth.xml`, `activity_main.xml`, `fragment_cart.xml`, `fragment_catalog.xml`, `fragment_orders.xml`, `fragment_prescription.xml`, `fragment_product_detail.xml` y `fragment_profile.xml` pinta `?android:attr/colorBackground`, que el tema ya pinta.
- `MissingQuantity` (4): en `values-es/strings_cart.xml:4`, `strings_catalog.xml:43`, `strings_main.xml:9` y `strings_orders.xml:12` falta la cantidad `many` (obligatoria en español desde Android 14).
- `PluralsCandidate` (1): `values/strings_cart.xml:50` formatea `%d` seguido de palabras; debe ser un `plurals`.
- `RtlSymmetry` (1): `fragment_catalog.xml:121` tiene `paddingEnd` sin `paddingStart`.
- `DisableBaselineAlignment` (4): `dialog_order_detail.xml:196`, `:246`, `:336` e `item_order.xml:12`.
- `UseCompoundDrawables` (3): `fragment_cart.xml:130`, `fragment_orders.xml:67`, `item_driver.xml:45`. Corrígelo solo si no cambia cómo se ve; si no, deja `tools:ignore="UseCompoundDrawables"` con un comentario de por qué.

## Archivos permitidos

- Todos los layouts de `app/src/main/res/layout/`
- Todos los `strings_*.xml` de `app/src/main/res/values/` y `app/src/main/res/values-es/` (no `strings.xml` ni `strings_errors.xml`)
- Los `.java` de `app/src/main/java/dev/yoner/boticaria/ui/` (solo para descripciones accesibles, encabezados, anuncios y el uso de los plurales que cambies)
- `app/src/test/java/dev/yoner/boticaria/AccessibilityLayoutsTest.java` (**nuevo**)

## Qué hacer

1. **Lint:** corrige todas las advertencias listadas arriba. En `Overdraw`, quita el fondo de la raíz (el tema ya lo pinta) y comprueba que ninguna pantalla dependa de él. Si cambias un `string` a `plurals`, actualiza el código que lo usa (`getQuantityString`) en inglés y español.
2. **Plurales en español:** todo `<plurals>` de `values-es/` tiene `one`, `many` y `other` (`many` igual que `other`).
3. **Revisión de accesibilidad, pantalla por pantalla** (ingreso, catálogo, detalle, carrito, recetas, pedidos, perfil y los diálogos):
   - todo `ImageButton`, botón solo de ícono, FAB o `ImageView` tocable tiene `android:contentDescription` desde `strings_*.xml` (en los botones repetidos por fila, el código la pone con el nombre del producto o domiciliario);
   - los `ImageView` decorativos tienen `android:importantForAccessibility="no"`;
   - todo lo tocable mide al menos `@dimen/touch_target` (48 dp) de alto y de ancho (con `minHeight`/`minWidth` o relleno);
   - los títulos de pantalla y de sección tienen `android:accessibilityHeading="true"`;
   - los grupos que se leen juntos (por ejemplo, el precio y su etiqueta, o la fila del domiciliario) usan `android:screenReaderFocusable="true"` en el contenedor o `importantForAccessibility` en los hijos, sin perder los botones;
   - los mensajes que cambian solos (total del carrito, etapa del pedido, contador de resultados) usan `android:accessibilityLiveRegion="polite"`.
4. **Prueba `AccessibilityLayoutsTest`** (JUnit sin Robolectric: lee los XML de `src/main/res/layout/` con `javax.xml.parsers.DocumentBuilder`; el directorio de trabajo de las pruebas es `app/`):
   - todo `ImageButton`, `FloatingActionButton` y `ImageView` con `android:clickable="true"` o `android:focusable="true"` tiene `android:contentDescription` (o un `tools:ignore="ContentDescription"` justificado porque el código la pone);
   - todo `ImageView` sin `contentDescription` tiene `android:importantForAccessibility="no"` (o el código la pone: lista esas excepciones por id en la prueba, con un comentario);
   - ningún layout tiene `android:text="` con un texto literal (solo `@string/…` o `tools:text`).
5. **Nada visual cambia** salvo tamaños táctiles que estuvieran por debajo de 48 dp. No cambies colores, tipografías ni márgenes del diseño.

## Criterios de aceptación

- [ ] `grep -rn 'android:background="?android:attr/colorBackground"' app/src/main/res/layout` no devuelve ninguna raíz de pantalla (solo vistas internas que lo necesiten, justificadas en tu respuesta).
- [ ] Cada `<plurals>` de `values-es/` tiene `quantity="many"`.
- [ ] `grep -rln "accessibilityHeading" app/src/main/res/layout | wc -l` da 7 o más.
- [ ] `tool/verificar.sh chore/oleada-3` sin fallas.

## Qué comprobará el jefe

`./gradlew lintDebug testDebugUnitTest` sin advertencias de vistas ni textos, y TalkBack en el celular en el catálogo y el carrito.
