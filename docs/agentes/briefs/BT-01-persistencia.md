# Brief BT-01 · Persistencia: entidades, Room, semilla y contraseñas

- **Rama:** `feat/bt-01-persistencia` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-01-persistencia`
- **Rama base:** `chore/fase-0` · **Verificación:** `tool/verificar.sh chore/fase-0`
- **Lee primero:** `AGENTS.md` y, completas, las secciones «Datos» y «Recursos» de `docs/arquitectura.md`.
- **Objetivo:** la capa de datos local queda nueva y segura: entidades con dinero en pesos enteros, cinco DAOs, la base `boticaria.db` versión 1 con el esquema exportado, una semilla genérica con la cuenta demo, y contraseñas con PBKDF2 en vez de texto plano.

## Contexto (por qué)

- `data/model/*.java` mezcla campos de Firebase (`isSynced`, `imageUrl` remotas), guarda precios en `double` y fechas como `String`.
- `data/local/BoticariaDao.java` es un solo DAO con `login` por correo **y contraseña en texto plano** (`SELECT * FROM users WHERE email = :email AND password = :password`).
- `data/local/BoticariaDatabase.java` va en la versión 4 con migraciones, `exportSchema = false` y una semilla con datos que ya no sirven.
- El `applicationId` es nuevo (`dev.yoner.boticaria`): se empieza en la versión 1, sin migraciones.

Tu rama **no compilará sola**: `BoticariaRepository`, `BoticariaViewModel` y la UI todavía usan las clases viejas. El agente BT-05 los reescribe en paralelo contra el mismo contrato. No los toques.

Room 2.6.1 (Java, `annotationProcessor`). `app/build.gradle.kts` ya pasa `room.schemaLocation = app/schemas`.

## Archivos permitidos

- `app/src/main/java/dev/yoner/boticaria/data/model/User.java`
- `app/src/main/java/dev/yoner/boticaria/data/model/Product.java`
- `app/src/main/java/dev/yoner/boticaria/data/model/DeliveryDriver.java`
- `app/src/main/java/dev/yoner/boticaria/data/model/Prescription.java`
- `app/src/main/java/dev/yoner/boticaria/data/model/Order.java`
- `app/src/main/java/dev/yoner/boticaria/data/model/OrderItem.java`
- `app/src/main/java/dev/yoner/boticaria/data/local/BoticariaDao.java` (**se borra**)
- `app/src/main/java/dev/yoner/boticaria/data/local/BoticariaDatabase.java`
- `app/src/main/java/dev/yoner/boticaria/data/local/UserDao.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/local/ProductDao.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/local/DriverDao.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/local/PrescriptionDao.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/local/OrderDao.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/local/SeedData.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/data/security/PasswordHasher.java` (**nuevo**)
- `app/src/test/java/dev/yoner/boticaria/testutil/LiveDataTestUtil.java` (**nuevo**)
- `app/src/test/java/dev/yoner/boticaria/data/security/PasswordHasherTest.java` (**nuevo**)
- `app/src/test/java/dev/yoner/boticaria/data/local/DaoTest.java` (**nuevo**)
- `app/src/test/java/dev/yoner/boticaria/data/local/SeedDataTest.java` (**nuevo**)

## Qué hacer

1. **Entidades** exactamente como la tabla «Entidades» de `docs/arquitectura.md`: nombres de tabla, campos, tipos, constantes (`CATEGORY_*`, `VEHICLE_*`, `PAYMENT_*`), claves foráneas (`ForeignKey.CASCADE` donde dice CASCADE) e índices (`@Index(value = "email", unique = true)`, etc.). Constructor vacío público + constructor completo `@Ignore`. `Prescription.orderId` es `Long` (puede ser null). Sin campos de sincronización.
2. **DAOs**: las cinco interfaces con las anotaciones y consultas del contrato, sin métodos extra. Borra `BoticariaDao.java`.
3. **BoticariaDatabase**: versión 1, `exportSchema = true`, las seis entidades, `NAME = "boticaria.db"`, `getInstance(Context)` como singleton con doble verificación y un `RoomDatabase.Callback` cuyo `onCreate` siembra en un `Executors.newSingleThreadExecutor()` propio con `SeedData.populate(getInstance(ctx), new PasswordHasher(), System.currentTimeMillis())`. `inMemory(Context)` con `Room.inMemoryDatabaseBuilder(...).allowMainThreadQueries().build()` y sin semilla. Sin `fallbackToDestructiveMigration` ni migraciones.
4. **SeedData**: las tablas «Catálogo», «Domiciliarios», «Usuaria demo», «Recetas de la demo» y «Pedidos de la demo» del contrato, con los mismos ids, textos, precios, nombres de imagen y montos. `populate` corre todo en `db.runInTransaction(...)` y no hace nada si `productDao().count() > 0`. Un día = `86_400_000L` ms. Las líneas de pedido copian `name`, `imageName` y `price` del producto. Escribe una descripción de 1 o 2 frases por producto, neutra, sin marcas ni dosis.
5. **PasswordHasher** según el contrato: PBKDF2-HMAC-SHA256 propio sobre `javax.crypto.Mac.getInstance("HmacSHA256")` (RFC 8018, bloques `INT(i)` big-endian), sal de 16 bytes con `SecureRandom`, hash de 32 bytes, formato `pbkdf2-sha256$<iteraciones>$<sal hex>$<hash hex>` en minúsculas, verificación con las iteraciones guardadas y `MessageDigest.isEqual`. `verify` devuelve `false` (nunca lanza) ante null, texto vacío, otro prefijo, iteraciones no numéricas o ≤ 0, o hex de longitud distinta. Hex con un ayudante propio (sin `java.util.Base64` ni `android.util.Base64`).
6. **LiveDataTestUtil** (lo usará también BT-05): `public static <T> T getOrAwaitValue(LiveData<T> liveData)` que observa con `observeForever`, espera hasta 2 s con un `CountDownLatch`, quita el observador y lanza `AssertionError` si no llegó valor.
7. **Pruebas** (JUnit 4; las de Room con `@RunWith(RobolectricTestRunner.class)`, `InstantTaskExecutorRule` y `BoticariaDatabase.inMemory(ApplicationProvider.getApplicationContext())`, cerrando la base en `@After`):
   - `PasswordHasherTest` (JVM puro, mismo paquete para usar `pbkdf2`):
     - RFC 7914 §11: `pbkdf2("passwd", "salt", 1, 64)` = `55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783`.
     - RFC 7914 §11: `pbkdf2("Password", "NaCl", 80000, 64)` = `4ddcd8f60b98be21830cee5ef22701f9641a4418d04c0414aeff08876b34ab56a1d425a1225833549adb841b51c9b3176a272bdebba1d078478f62b397f33c8d`.
     - `pbkdf2("demo1234", 000102030405060708090a0b0c0d0e0f, 1000, 32)` = `7d0ed2cbeb44619e7269fe6b84b8dfaee7e2edc1dd3caf18a065fdf601b4c285`.
     - `new PasswordHasher(1000).hash("demo1234")` casa con `^pbkdf2-sha256\$1000\$[0-9a-f]{32}\$[0-9a-f]{64}$`; dos hashes de la misma clave son distintos; `verify` acierta con la clave correcta y falla con otra; `new PasswordHasher(5).verify(...)` acepta un hash hecho con 1000 (usa las iteraciones guardadas); los textos mal formados de la regla 5 devuelven `false`.
   - `DaoTest`:
     - correo repetido lanza `SQLiteConstraintException`, y `findByEmail` lo encuentra;
     - `observeAvailable` excluye a un domiciliario no disponible y ordena por calificación;
     - `observeForUser` de pedidos y recetas ordena del más reciente al más viejo;
     - `attachToOrder` devuelve 1 la primera vez y 0 si la receta ya tiene pedido;
     - al borrar el usuario (`db.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM users WHERE id = ?", new Object[]{id})`) se borran en cascada sus pedidos, sus líneas y sus recetas.
   - `SeedDataTest` (con `new PasswordHasher(1000)` y un `now` fijo):
     - 17 productos con ids 1..17 en el orden de la tabla y `imageName` únicos que empiezan por `img_prod_`; solo los ids 2 y 7 piden fórmula; categorías válidas; precios de la tabla;
     - 4 domiciliarios;
     - Ana existe con su correo, y `verify(DEMO_PASSWORD, passwordHash)` da `true`;
     - pedidos 1027, 1031 y 1038 con los montos de la tabla, y la suma de sus líneas igual al subtotal;
     - receta 1 con `orderId` 1038 y receta 2 con `orderId` null;
     - llamar `populate` dos veces deja 17 productos y 3 pedidos;
     - un pedido nuevo insertado sin id recibe el 1039;
     - ningún nombre ni descripción contiene (sin distinguir mayúsculas) `dolex`, `advil`, `tylenol`, `colgate`, `head & shoulders`, `pedialyte`, `huggies`, `pampers`, `bayer`, `genfar`, `rebaja`, `cruz verde`, `farmatodo`, `locatel` ni `pasteur`;
     - cada `imageName`, `avatarName` y cada `imagePath` con prefijo `drawable:` existe como drawable: `context.getResources().getIdentifier(nombre, "drawable", context.getPackageName()) != 0` (las ilustraciones las dibuja BT-04 en paralelo; el jefe corre esta prueba con todo integrado).

## Criterios de aceptación

- [ ] `grep -rn "password = :password\|BoticariaDao\b\|isSynced\|fallbackToDestructiveMigration" app/src/main/java` no devuelve nada.
- [ ] `grep -n "version = 1, exportSchema = true" app/src/main/java/dev/yoner/boticaria/data/local/BoticariaDatabase.java` devuelve una línea.
- [ ] `grep -rn "double" app/src/main/java/dev/yoner/boticaria/data/model` solo encuentra `rating`.
- [ ] Las firmas públicas coinciden con `docs/arquitectura.md` (el jefe las compara una a una).
- [ ] Las tres clases de prueba existen y cubren cada viñeta del paso 7.
- [ ] `tool/verificar.sh chore/fase-0` sin fallas.

## Qué se probará en el celular (lo hace el humano)

Instalación limpia: «Entrar con la cuenta demo» abre la app con 17 productos, 4 domiciliarios, 3 pedidos entregados y 2 recetas.
