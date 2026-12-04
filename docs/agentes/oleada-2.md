# Oleada 2 · Reglas comunes de las pantallas

Cada agente de la oleada 2 rehace **una** pantalla (o la estructura) sobre la
capa de datos, el dominio, el tema y las ilustraciones de la oleada 1, que ya
están en su rama base. Estas reglas valen para todos los briefs BT-06 a
BT-12, además de `AGENTS.md`.

## Antes de escribir

1. Lee `docs/arquitectura.md` completo (sobre todo «Interfaz») y la parte de
   tu pantalla en `docs/diseno.md`.
2. Mira tu pantalla en `docs/diseno/propuesta-1.png` y `propuesta-2.png`
   (claro y oscuro) y en `docs/diseno/maquetas.html` (código de la maqueta).
   La app se debe ver así; los datos son los de la semilla.
3. Lee el código **real** que vas a usar, sin modificarlo:
   - `BoticariaRepository`, `CartStore`, `BoticariaApp`, las entidades y `domain/`;
   - el tema: `res/values/styles.xml`, `dimens.xml`, `attrs.xml`, `themes.xml` y `res/color/`;
   - los fondos `bg_*` y los íconos `ic_*` / `img_*`.

   Usa sus nombres exactos. Si algo que necesitas no existe, repórtalo; no lo crees fuera de tus archivos.

## Cómo se construye una pantalla

- **ViewBinding** siempre; nada de `findViewById` salvo el
  `R.id.bottomNavigation` para anclar un `Snackbar`.
- **ViewModel** propio que `extends AndroidViewModel`, con dos constructores:
  `(Application)` toma `BoticariaApp.from(app).repository()` y `.cart()`, y
  `(Application, BoticariaRepository, CartStore)` es el que hace el trabajo
  (lo usan las pruebas). Estado en `LiveData`; mensajes y navegación con
  `LiveData<Event<…>>` (`ui/common/Event`).
- **No uses `BoticariaViewModel`** (fachada de la oleada 1; BT-06 la borra) ni
  los DAOs.
- **Listas:** `RecyclerView` con `ListAdapter` + `DiffUtil.ItemCallback`;
  nunca `notifyDataSetChanged`.
- **Material:** `MaterialCardView`, `MaterialButton`, `ChipGroup`/`Chip`,
  `TextInputLayout`, `MaterialButtonToggleGroup`, `MaterialAlertDialogBuilder`
  y `Snackbar` anclado a la barra inferior
  (`setAnchorView(requireActivity().findViewById(R.id.bottomNavigation))`).
- **Imágenes:** `Images.drawableId(context, nombre)` para `img_*`; nunca
  `getIdentifier` suelto.
- **Dinero:** `Money.format`.
- **Fechas:** `Dates.shortDate`.
- **Estados:** `OrderStatusSimulator` y `PrescriptionState`. No recalcules
  nada que ya calcule `domain/`.
- **Sin colores, tamaños ni textos fijos.** Atributos del tema, `@dimen/…`,
  `@style/…` y tus `strings_<área>.xml` (inglés en `values/`, español en
  `values-es/`, mismas claves; `plurals` para cantidades; `%1$s` para
  formatos). En los layouts, `tools:text` para la vista previa.
- **API 24:** sin `paddingHorizontal`, `paddingVertical`,
  `layout_marginHorizontal` ni `layout_marginVertical` (no existen antes de
  la API 26): usa `paddingStart/End/Top/Bottom` y `layout_marginStart/End/Top/Bottom`.
- **Accesibilidad:** áreas táctiles de 48 dp; `contentDescription` en
  botones de ícono e imágenes que informan; los títulos de sección con
  `ViewCompat.setAccessibilityHeading(vista, true)`; el precio y la
  cantidad se leen juntos en las filas (`contentDescription` de la fila
  cuando hace falta).
- **Insets:** los fragmentos no manejan insets (lo hace `MainActivity`).
- **Estados de la pantalla:** cada lista tiene estado vacío con ícono, texto y
  acción, tal como dice tu brief.

## Trampas conocidas (aprendidas en la oleada 1)

- **Clases R no transitivas (AGP 9):** `R` de la app solo tiene lo declarado
  en este módulo. Los atributos y estilos de Material o AppCompat van con su
  paquete: `com.google.android.material.R.attr.colorPrimary`,
  `androidx.appcompat.R.attr.colorPrimary`,
  `com.google.android.material.R.style.…`. En XML, `?attr/colorPrimary`
  funciona igual.
- **Vectores con `?attr/colorControlNormal`** necesitan un contexto con el
  tema (`ContextThemeWrapper(context, R.style.Theme_Boticaria)`) para
  inflarse en Robolectric.
- `Widget.Material3.Button` trae `maxWidth` de 320 dp y forma de píldora: usa
  los estilos `Widget.Boticaria.*`, que ya lo corrigen.

## Pruebas

Una clase de prueba por ViewModel en
`app/src/test/java/dev/yoner/boticaria/ui/<área>/`, con
`@RunWith(RobolectricTestRunner.class)` e `InstantTaskExecutorRule`. Usa el
constructor de tres argumentos con:

- `BoticariaDatabase.inMemory(...)` y `SeedData.populate(db, new PasswordHasher(1000), NOW)`;
- un `BoticariaRepository` con ejecutores `Runnable::run` y reloj fijo;
- un `SessionStore` real, limpio en `@Before`;
- un `CartStore` nuevo.

Lee los valores con `LiveDataTestUtil.getOrAwaitValue`. No hay librería de
pruebas de fragmentos: se prueba el ViewModel.

## Verificación

`tool/verificar.sh <rama-base>` sin fallas en **todos** tus archivos (en
esta oleada no hay archivos ignorados).
