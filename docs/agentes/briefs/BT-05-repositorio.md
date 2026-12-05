# Brief BT-05 · Repositorio local, sesión, carrito y adiós a Firebase

- **Rama:** `feat/bt-05-repositorio` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-05-repositorio`
- **Rama base:** `chore/fase-0` · **Verificación:** `IGNORAR='/ui/|/MainActivity\.java$' tool/verificar.sh chore/fase-0`
- **Lee primero:** `AGENTS.md` y `docs/arquitectura.md` completo (contratos de dominio, datos, sesión, carrito, repositorio y Application).
- **Objetivo:** la app queda 100 % local: un `BoticariaRepository` nuevo sobre Room con sesión persistente, contraseñas con hash y pedidos en transacción; un carrito compartido; tema configurable; una `Application` que reparte las piezas; y ni rastro de Firebase, Retrofit ni permisos de red. La UI actual sigue compilando y funcionando hasta que la oleada 2 la reemplace.

## Contexto (por qué)

- `data/repository/BoticariaRepository.java` (827 líneas) mezcla Room con oyentes de Firestore y Storage; `data/remote/` trae Retrofit, un `MockInterceptor` y `NetworkMonitor`.
- La sesión es un `static User loggedInUser`: se pierde al cerrar la app.
- `BoticariaViewModel` crea su propio repositorio en cada pantalla y deja oyentes `observeForever` sin quitar (fugas), y calcula totales con `double`.
- `AndroidManifest.xml` pide `INTERNET`, `ACCESS_NETWORK_STATE`, `READ_MEDIA_IMAGES` y `READ_EXTERNAL_STORAGE`, y no declara una `Application`.

En paralelo, **BT-01** reescribe entidades, DAOs, `BoticariaDatabase`, `SeedData`, `PasswordHasher` y `testutil/LiveDataTestUtil`; **BT-02** crea `domain/` (`CartLine`, `CartCalculator`, `Coupons`, `TextMatcher`…); **BT-04** dibuja `@mipmap/ic_launcher`. Úsalos tal como dice `docs/arquitectura.md`, sin copiarlos ni reescribirlos. Tu rama no compilará hasta que el jefe junte las cinco.

## Archivos permitidos

- `app/src/main/java/dev/yoner/boticaria/BoticariaApp.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/session/SessionStore.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/prefs/ThemePrefs.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/cart/CartStore.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/repository/BoticariaRepository.java` (se reescribe)
- `app/src/main/java/dev/yoner/boticaria/data/repository/Callback.java`, `OrderRequest.java` (**nuevos**)
- `app/src/main/java/dev/yoner/boticaria/data/remote/` (**se borra entera**)
- `app/src/main/java/dev/yoner/boticaria/data/viewmodel/BoticariaViewModel.java` (fachada temporal)
- `app/src/main/java/dev/yoner/boticaria/MainActivity.java` y `app/src/main/java/dev/yoner/boticaria/ui/**/*.java` (**solo** arreglos para compilar)
- `app/src/main/res/values/strings_errors.xml`, `app/src/main/res/values-es/strings_errors.xml` (**nuevos**)
- `app/src/main/AndroidManifest.xml`
- `app/build.gradle.kts`, `gradle/libs.versions.toml`, `build.gradle.kts` (raíz)
- `app/src/test/java/dev/yoner/boticaria/data/repository/BoticariaRepositoryTest.java` (**nuevo**)
- `app/src/test/java/dev/yoner/boticaria/data/cart/CartStoreTest.java` (**nuevo**)
- `app/src/test/java/dev/yoner/boticaria/data/session/SessionStoreTest.java` (**nuevo**)
- `app/src/test/java/dev/yoner/boticaria/data/prefs/ThemePrefsTest.java` (**nuevo**)

## Qué hacer

1. **Dependencias.** Quita Retrofit, `converter-gson`, Gson y el BoM y las librerías de Firebase de `app/build.gradle.kts`, y sus entradas de `gradle/libs.versions.toml`. Comprueba que en `build.gradle.kts` de la raíz no queda el plugin `com.google.gms.google-services`. No agregues nada.
2. **Manifiesto.** Borra los 4 permisos; `android:name=".BoticariaApp"`; `android:icon="@mipmap/ic_launcher"` y `android:roundIcon="@mipmap/ic_launcher_round"`. Lo demás igual.
3. **Borra `data/remote/`** y cualquier `import` de `com.google.firebase`, `retrofit2`, `okhttp3` o `com.google.gson` que quede.
4. **SessionStore, ThemePrefs, CartStore, Callback, OrderRequest y BoticariaApp** con las firmas exactas del contrato. `BoticariaApp`: un `Executors.newSingleThreadExecutor()` para `io`, `ContextCompat.getMainExecutor(this)` para `main`, `System::currentTimeMillis` como reloj, `BoticariaDatabase.getInstance(this)`, `new PasswordHasher()`; repositorio y base perezosos y sincronizados; `onCreate` solo llama `themePrefs().apply()`.
5. **BoticariaRepository** con las firmas y reglas del contrato (sección «Repositorio»):
   - `currentUser()`: `Transformations.switchMap` sobre un `MutableLiveData<Long>` con el id de la sesión; con −1 entrega `null`.
   - Toda operación de escritura y todo hash corren en `io`; el `Callback` se entrega con `main.execute(...)`. Las excepciones de Room se convierten en `error_generic` (nunca se tragan en silencio ni se imprimen).
   - `placeOrder`: valida en el orden del contrato, calcula con `CartCalculator.summarize`, y en `db.runInTransaction` inserta el pedido, las líneas (copiando `name`, `imageName` y `unitPrice` de cada `CartLine`) y llama `attachToOrder`; si `attachToOrder` devuelve 0, la transacción falla con `error_prescription_in_use`.
   - `prescriptions()`, `orders()`: `switchMap` sobre el id de la sesión.
6. **Textos de error** `strings_errors.xml` (inglés) y `values-es/strings_errors.xml` (español) con las 13 claves del contrato. Ej.: `error_invalid_credentials` = «Incorrect email or password.» / «Correo o contraseña incorrectos.»
7. **Fachada temporal `BoticariaViewModel`.** La UI vieja se reescribe en la oleada 2; mientras tanto debe compilar y funcionar de punta a punta (ingresar, catálogo con filtro y búsqueda, carrito, pedir, ver pedidos, subir y borrar recetas, perfil, cerrar sesión). Reescribe el ViewModel como una capa delgada sobre `BoticariaApp.from(app).repository()` y `.cart()` (sin crear repositorios propios, sin `observeForever` sin quitar, filtros con `MediatorLiveData` y `TextMatcher`, totales con `CartCalculator`), con un comentario de clase que diga que se borra en la oleada 2. En `MainActivity` y `ui/` cambia **solo** lo necesario para compilar con las entidades, el repositorio y la fachada nuevos:
   - quita el banner de conexión de `MainActivity` (código Java; los views del layout se quedan);
   - la sesión se comprueba con `repository().hasSession()`;
   - precios con `Money.format`;
   - categorías con `Product.CATEGORY_*`;
   - imágenes con `getIdentifier(imageName, "drawable", …)`;
   - pago con `Order.PAYMENT_*`;
   - la etapa del pedido con `OrderStatusSimulator`;
   - borra el formulario de tarjeta de `CartFragment` si su código deja de compilar (no hay que pedir datos de tarjeta).

   No rediseñes nada y no muevas textos a recursos en estos archivos: eso es de la oleada 2. `tool/verificar.sh` ignora esos archivos (variable `IGNORAR`).
8. **Pruebas** (JUnit 4; Robolectric donde haya `Context`; `InstantTaskExecutorRule`; base `BoticariaDatabase.inMemory`, ejecutores `Runnable::run`, reloj fijo, `new PasswordHasher(1000)`, `SeedData.populate(db, hasher, NOW)` y `LiveDataTestUtil.getOrAwaitValue` de BT-01):
   - `BoticariaRepositoryTest`:
     - `loginDemo` deja la sesión en Ana (`currentUserId` 1, `currentUser` con su nombre);
     - el ingreso con el correo en mayúsculas y con espacios funciona;
     - una clave errada y un correo inexistente dan el mismo `error_invalid_credentials`;
     - el registro con correo repetido, correo inválido, clave de 7 caracteres o campos vacíos da su error;
     - un registro válido abre sesión y guarda un hash que no es la clave y que `verify` acepta;
     - `updateProfile` cambia nombre, teléfono y dirección sin tocar el correo;
     - `logout` deja `hasSession` en false y `currentUser` en null;
     - `placeOrder` con Acetaminofén × 1 y `BOTICARIA10` guarda el pedido 1039 con subtotal 3.200, descuento 320, envío 5.000 y total 7.880, con su línea copiada;
     - con Amoxicilina y sin receta da `error_prescription_required`; con la receta 2, la adjunta al pedido; un segundo pedido con la receta 2 da `error_prescription_in_use`;
     - dan su error: el carrito vacío, el domiciliario inexistente, el pago inválido, la dirección vacía y pedir sin sesión;
     - `deletePrescription` de la receta 1 (adjunta) falla; la de un archivo en `filesDir` borra la fila y el archivo;
     - `orders()` y `prescriptions()` solo traen los de la sesión.
   - `CartStoreTest`:
     - agregar el mismo producto suma cantidades y conserva el orden;
     - `increment`, `decrement` (en 1 quita la línea), `remove` y `clear`;
     - `unitCount`;
     - `lines()` no se puede modificar desde afuera.
   - `SessionStoreTest`: −1 por defecto, `save` y `clear`.
   - `ThemePrefsTest`: `MODE_SYSTEM` por defecto; `setMode(MODE_DARK)` persiste y deja `AppCompatDelegate.getDefaultNightMode()` en `MODE_NIGHT_YES`.

## Criterios de aceptación

- [ ] `grep -rni "firebase\|retrofit\|okhttp\|gson\|NetworkMonitor\|google-services" app/src/main app/build.gradle.kts gradle/libs.versions.toml build.gradle.kts` no devuelve nada.
- [ ] `grep -n "uses-permission" app/src/main/AndroidManifest.xml` no devuelve nada y `grep -n 'android:name=".BoticariaApp"' app/src/main/AndroidManifest.xml` devuelve una línea.
- [ ] `grep -rn "static User\|loggedInUser\|observeForever" app/src/main/java` no devuelve nada.
- [ ] `grep -rn "new BoticariaRepository" app/src/main/java` solo aparece en `BoticariaApp.java`.
- [ ] Las firmas públicas coinciden con `docs/arquitectura.md`.
- [ ] Cada viñeta del paso 8 tiene su prueba.
- [ ] `IGNORAR='/ui/|/MainActivity\.java$' tool/verificar.sh chore/fase-0` sin fallas.

## Qué se probará en el celular (lo hace el humano)

Con BT-01 a BT-04 integrados:

1. Instalar, entrar con `ana@demo.boticaria` / `demo1234`, cerrar la app y volver a abrirla: sigue con la sesión.
2. Pedir algo y ver el pedido en «Pedidos».
3. Cerrar sesión.
4. En Ajustes de Android → Apps → Boticaria → Permisos no aparece ningún permiso.
