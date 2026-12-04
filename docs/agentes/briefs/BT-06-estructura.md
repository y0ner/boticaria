# Brief BT-06 · Estructura: actividad principal, navegación y ayudantes

- **Rama:** `feat/bt-06-estructura` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-06-estructura`
- **Rama base:** la indicada por el jefe al lanzar (con la oleada 1 integrada) · **Verificación:** `tool/verificar.sh <rama-base>`
- **Lee primero:** `AGENTS.md`, `docs/agentes/oleada-2.md` y la sección «Interfaz» de `docs/arquitectura.md`.
- **Objetivo:** la app tiene un esqueleto moderno: de borde a borde en Android 15 y 16, barra inferior con las 5 pestañas y el contador del carrito, navegación por un único `MainNavigator`, atrás predecible, y los ayudantes `Images`, `Dates` y `Event` que usan las demás pantallas.

## Contexto (por qué)

- `MainActivity.java` muestra un banner de conexión (ya no hay red), carga fragmentos sin manejar la pila ni la recreación, y en Android 15+ la barra de estado queda transparente sobre el contenido porque nadie maneja los insets.
- `activity_main.xml` usa colores fijos, un `CardView` del banner y márgenes `Horizontal` (API 26).
- `bottom_nav_menu.xml` tiene títulos fijos, íconos viejos y el id `navigation_prescription` (pasa a `navigation_prescriptions`).
- `data/viewmodel/BoticariaViewModel.java` es la fachada temporal de la oleada 1: con esta oleada ya nadie la usa y **se borra**.

Los otros 6 agentes rehacen en paralelo `CatalogFragment`, `ProductDetailFragment`, `PrescriptionFragment`, `CartFragment`, `OrdersFragment`, `ProfileFragment` y `AuthActivity` (los nombres de clase no cambian) y usan tu `MainNavigator`, `Images`, `Dates` y `Event` tal como dice el contrato.

## Archivos permitidos

- `app/src/main/java/dev/yoner/boticaria/MainActivity.java`
- `app/src/main/java/dev/yoner/boticaria/ui/MainNavigator.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/ui/common/Images.java`, `Dates.java`, `Event.java` (**nuevos**)
- `app/src/main/java/dev/yoner/boticaria/data/viewmodel/BoticariaViewModel.java` (**se borra**)
- `app/src/main/res/layout/activity_main.xml`
- `app/src/main/res/menu/bottom_nav_menu.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values/strings_main.xml`, `app/src/main/res/values-es/strings_main.xml` (**nuevos**)
- `app/src/test/java/dev/yoner/boticaria/ui/common/ImagesTest.java`, `DatesTest.java`, `EventTest.java` (**nuevos**)

## Qué hacer

1. **`activity_main.xml`:** raíz con `android:id="@+id/main"`, una `View` `@+id/statusBarScrim` arriba (alto 0, lo fija el código), `FragmentContainerView` `@+id/fragmentContainer` entre la franja y la barra, y `BottomNavigationView` `@+id/bottomNavigation` (estilo por defecto del tema, `app:menu="@menu/bottom_nav_menu"`). Sin banner ni colores fijos; fondo `?android:attr/colorBackground`.
2. **Menú:** los 5 destinos en el orden del contrato con `ic_nav_*` y títulos de `strings_main.xml` («Catalog» / «Catálogo», «Prescriptions» / «Recetas», «Cart» / «Carrito», «Orders» / «Pedidos», «Profile» / «Perfil»).
3. **`MainActivity`** (implementa `MainNavigator`):
   - `EdgeToEdge.enable(this)` antes de `setContentView`.
   - Sin sesión (`BoticariaApp.from(this).repository().hasSession()` en false): abre `AuthActivity` y `finish()`.
   - Insets con `ViewCompat.setOnApplyWindowInsetsListener` sobre la raíz:
     - la franja `statusBarScrim` toma el alto del inset superior y el color `?attr/colorPrimary` en claro o `?android:attr/colorBackground` en oscuro (`MaterialColors.getColor`);
     - con el teclado abierto, el contenedor recibe padding inferior = alto del teclado − alto de la barra inferior (mínimo 0);
     - la barra inferior consume el inset de navegación.
   - `WindowCompat.getInsetsController(...)`: íconos de la barra de estado siempre claros; los de navegación oscuros en tema claro.
   - Pestañas: al elegir una, vacía la pila (`popBackStack(null, POP_BACK_STACK_INCLUSIVE)`) y reemplaza el fragmento con `setReorderingAllowed(true)`. Al volver a tocar la pestaña activa, vacía la pila (vuelve del detalle al catálogo).
   - Recreación (girar, cambiar tema): si `savedInstanceState != null` no vuelvas a poner el fragmento.
   - `showTab(id)` = `bottomNavigation.setSelectedItemId(id)`. `showProductDetail(id)` = reemplaza con `ProductDetailFragment.newInstance(id)` y `addToBackStack`.
   - Atrás (`OnBackPressedCallback`): saca de la pila si hay algo; si no y la pestaña no es Catálogo, va a Catálogo; si no, deja que el sistema cierre.
   - Contador del carrito: observa `BoticariaApp.from(this).cart().unitCount()`; con 0 se oculta, si no muestra el número con fondo `?attr/colorPrimary` y texto `?attr/colorOnPrimary`, y `contentDescription` con un `plurals` («1 product in your cart» / «1 producto en tu carrito»).
4. **Ayudantes** `ui/common` con las firmas del contrato. `Images.drawableId` acepta `null`, `""`, nombres con y sin el prefijo `drawable:` y devuelve 0 para rutas de archivo (empiezan por `/`) y nombres inexistentes. `Event` es seguro para usar desde el hilo principal.
5. Borra `data/viewmodel/BoticariaViewModel.java` (y la carpeta si queda vacía).
6. `strings.xml`: solo `app_name` con `translatable="false"`.
7. **Pruebas:**
   - `ImagesTest` (Robolectric): `img_prod_acetaminofen`, `drawable:img_rx_demo_1` ≠ 0; `/data/user/0/x.jpg`, `null`, `""` y `no_existe` = 0.
   - `DatesTest` (Robolectric): en `@Config(qualifiers = "es")` y `"en"`, el texto no está vacío y contiene el año.
   - `EventTest` (JVM): `consume` devuelve el valor una sola vez y `peek` siempre.

## Criterios de aceptación

- [ ] `test ! -e app/src/main/java/dev/yoner/boticaria/data/viewmodel/BoticariaViewModel.java` y `grep -rn "BoticariaViewModel" app/src` no devuelve nada.
- [ ] `grep -n "connectionBanner\|setStatusBarColor\|statusBarColor" -r app/src/main` no devuelve nada.
- [ ] `grep -n "navigation_prescription\"" app/src/main/res/menu/bottom_nav_menu.xml` no devuelve nada (el id es `navigation_prescriptions`).
- [ ] `MainActivity` implementa `MainNavigator` con las firmas exactas.
- [ ] `tool/verificar.sh <rama-base>` sin fallas.

## Qué se probará en el celular (lo hace el humano)

1. En Android 16 la barra de estado se ve roja (claro) u oscura (oscuro), sin contenido debajo.
2. El contador del carrito cambia al agregar productos.
3. Girar el celular no reinicia la pestaña.
4. Atrás: detalle → catálogo → (desde otra pestaña) catálogo → salir.
