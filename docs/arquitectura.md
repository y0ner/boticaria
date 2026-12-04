# Arquitectura de Boticaria

App Android nativa en Java. Todo vive en el celular: SQLite con Room, sin
servidor, sin red y sin cuentas en la nube. Es una app de demostración: los
pedidos no llegan a ninguna droguería real y su estado avanza solo con el
tiempo.

Este archivo es el **contrato** entre los agentes: nombres de paquetes, clases,
firmas públicas, tablas y recursos. Quien implementa una pieza respeta estas
firmas al pie de la letra; quien la usa confía en ellas aunque todavía no estén
escritas en su rama. Si una firma no alcanza, se reporta al jefe; no se
inventa otra.

## Paquetes

```
dev.yoner.boticaria
├── BoticariaApp                      Application: crea y guarda las piezas compartidas
├── MainActivity                      contenedor con la barra inferior
├── domain/                           Java puro (sin android.*): reglas del negocio
│   ├── Money, Coupons, TextMatcher
│   ├── CartLine, CartSummary, CartCalculator
│   └── OrderStage, OrderStatusSimulator, PrescriptionState
├── data/
│   ├── model/                        entidades de Room
│   ├── local/                        BoticariaDatabase, DAOs y SeedData
│   ├── security/PasswordHasher       PBKDF2-HMAC-SHA256
│   ├── session/SessionStore          usuario con sesión (SharedPreferences)
│   ├── prefs/ThemePrefs              tema automático/claro/oscuro
│   ├── cart/CartStore                carrito en memoria, compartido por las pantallas
│   └── repository/                   BoticariaRepository, Callback, OrderRequest
└── ui/
    ├── auth/  catalog/  cart/  prescription/  orders/  profile/
    └── (cada pantalla con su Fragment o Activity, su ViewModel y sus adaptadores)
```

Reglas de dependencia: `ui → data → domain`. `domain` no importa nada de
`data`, `ui` ni `android.*`. Las pantallas nunca usan los DAOs directamente:
siempre pasan por `BoticariaRepository` y `CartStore`.

## Hilos

- Room nunca corre en el hilo principal (salvo en las pruebas, con
  `BoticariaDatabase.inMemory`).
- `BoticariaRepository` recibe dos `Executor`: `io` (un solo hilo de fondo)
  para la base de datos y el hash de contraseñas, y `main` para entregar el
  resultado. **Todo `Callback` se invoca en el ejecutor `main`.**
- Las lecturas que la interfaz observa son `LiveData` de Room.
- `CartStore` se usa solo desde el hilo principal (`setValue`).

## Dominio (`dev.yoner.boticaria.domain`)

Clases `final`, inmutables, sin estado global. Dinero en **pesos enteros**
(`long`), nunca `double`.

```java
public final class Money {
    /** 12900 → "$ 12.900"; 0 → "$ 0"; -5000 → "-$ 5.000". Punto de miles y
     *  un espacio normal tras el signo, sin importar el Locale del sistema. */
    public static String format(long pesos);
}

public final class Coupons {
    public static final String BOTICARIA10 = "BOTICARIA10";   // 10 %
    public static final String SALUD20 = "SALUD20";           // 20 %
    public static final String BIENVENIDA15 = "BIENVENIDA15"; // 15 %
    public static final String AHORRO5 = "AHORRO5";           // 5 %
    /** Código en mayúsculas y sin espacios alrededor, o null si no existe (null y "" incluidos). */
    public static String normalize(String code);
    /** Porcentaje 0–100; 0 si el código no existe. */
    public static int percentFor(String code);
    public static boolean isValid(String code);
}

public final class TextMatcher {
    /** Minúsculas, sin tildes ni diéresis (java.text.Normalizer NFD), espacios
     *  colapsados y recortados. null → "". */
    public static String normalize(String text);
    /** true si la consulta está vacía; si no, cada palabra de la consulta
     *  aparece dentro del texto normalizado. "acetaminofen 500" casa con
     *  "Acetaminofén 500 mg". */
    public static boolean matches(String text, String query);
}

public final class CartLine {
    /** quantity ≥ 1 y unitPrice ≥ 0, si no IllegalArgumentException. */
    public CartLine(long productId, String name, String imageName, long unitPrice,
                    int quantity, boolean requiresPrescription);
    public long productId();  public String name();  public String imageName();
    public long unitPrice();  public int quantity();  public boolean requiresPrescription();
    public long lineTotal();                      // unitPrice × quantity
    public CartLine withQuantity(int quantity);   // copia con otra cantidad
    // equals/hashCode por todos los campos
}

public final class CartSummary {
    public int units();                 // suma de cantidades
    public long subtotal();             // suma de lineTotal
    public int discountPercent();       // 0 si no hay cupón válido
    public String couponCode();         // normalizado, o null si no es válido
    public long discount();             // sobre el subtotal, nunca sobre el envío
    public long shipping();
    public long total();                // subtotal − discount + shipping
    public boolean requiresPrescription();  // alguna línea la requiere
    public boolean isEmpty();           // units == 0
}

public final class CartCalculator {
    public static final long SHIPPING_FEE = 5_000;
    public static final int FREE_SHIPPING_MIN_UNITS = 3;
    /** lines puede ser vacía (todo en 0). Envío: 0 si no hay unidades; 5.000 si
     *  hay 1 o 2 unidades; gratis desde 3. Descuento: Math.round(subtotal × % / 100.0). */
    public static CartSummary summarize(java.util.List<CartLine> lines, String couponCode);
}

public enum OrderStage {
    RECEIVED, PREPARED, ON_THE_WAY, DELIVERED;
    public int stepNumber();            // 1, 2, 3, 4
}

public final class OrderStatusSimulator {
    public static final long PREPARED_AFTER_MS   =  2 * 60_000L;
    public static final long ON_THE_WAY_AFTER_MS =  5 * 60_000L;
    public static final long DELIVERED_AFTER_MS  = 15 * 60_000L;
    /** Etapa según el tiempo transcurrido desde createdAt (si now < createdAt: RECEIVED). */
    public static OrderStage stageAt(long createdAtMillis, long nowMillis);
    /** Minutos que faltan para DELIVERED, redondeados hacia arriba; 0 si ya se entregó. */
    public static int minutesToDelivery(long createdAtMillis, long nowMillis);
    /** Milisegundos hasta el próximo cambio de etapa; -1 si ya está entregado. */
    public static long millisToNextStage(long createdAtMillis, long nowMillis);
}

public enum PrescriptionState {
    AVAILABLE, ATTACHED, USED;
    /** orderId null → AVAILABLE; pedido DELIVERED → USED; cualquier otra etapa → ATTACHED.
     *  orderStage solo se mira si orderId no es null (si es null con orderId → ATTACHED). */
    public static PrescriptionState of(Long orderId, OrderStage orderStage);
}
```

## Datos

### Entidades (`data.model`)

Campos privados con getters y setters; constructor vacío público (lo usa Room)
y un constructor completo anotado `@Ignore` (lo usan la semilla y las
pruebas, sin el `id` cuando es autogenerado). Los textos de enumeración se
guardan como `String` con las constantes indicadas.

| Entidad · tabla | Campos (tipo) | Notas |
| :--- | :--- | :--- |
| `User` · `users` | `id` long PK auto · `name` String · `email` String · `passwordHash` String · `phone` String · `address` String · `createdAt` long | Índice único en `email`; el correo se guarda recortado y en minúsculas. `passwordHash` en el formato de `PasswordHasher`. |
| `Product` · `products` | `id` long PK (no auto: lo fija la semilla) · `name` · `presentation` · `activeIngredient` (null si no aplica) · `description` · `price` long · `category` · `imageName` · `requiresPrescription` boolean | `category` ∈ `Product.CATEGORY_MEDICINES = "medicines"`, `CATEGORY_PERSONAL_CARE = "personal_care"`, `CATEGORY_BABY = "baby"`, `CATEGORY_WELLNESS = "wellness"`. `imageName` = nombre de un drawable (`img_prod_*`). |
| `DeliveryDriver` · `drivers` | `id` long PK (no auto) · `name` · `phone` · `rating` double · `vehicle` · `plate` (null en bicicleta) · `avatarName` · `available` boolean | `vehicle` ∈ `VEHICLE_MOTORCYCLE = "motorcycle"`, `VEHICLE_BICYCLE = "bicycle"`. `avatarName` = `img_avatar_1..4`. |
| `Prescription` · `prescriptions` | `id` long PK auto · `userId` long · `title` · `imagePath` · `notes` (null) · `createdAt` long · `consentAccepted` boolean · `orderId` **Long** (null) | FK `userId → users.id` CASCADE, índices en `userId` y `orderId`. `imagePath` es `drawable:<nombre>` para las de la semilla o la ruta absoluta de una copia en `filesDir/recetas/`. Sin FK a `orders` (evita el ciclo). |
| `Order` · `orders` | `id` long PK auto · `userId` long · `driverId` long · `subtotal` long · `discount` long · `shipping` long · `total` long · `couponCode` (null) · `paymentMethod` · `address` · `createdAt` long | FK `userId → users.id` CASCADE y `driverId → drivers.id`; índices en ambos. `paymentMethod` ∈ `PAYMENT_CASH = "cash"`, `PAYMENT_CARD_TERMINAL = "card_terminal"`. La etapa **no se guarda**: se calcula con `OrderStatusSimulator` desde `createdAt`. |
| `OrderItem` · `order_items` | `id` long PK auto · `orderId` long · `productId` long · `productName` · `imageName` · `unitPrice` long · `quantity` int | FK `orderId → orders.id` CASCADE, índice en `orderId`. Copia nombre, imagen y precio del momento de la compra. |

### DAOs (`data.local`)

Interfaces de Room. Las que devuelven `LiveData` son para observar; las demás
se llaman desde el hilo `io`.

```java
@Dao public interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT) long insert(User user);
    @Update int update(User user);
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1") User findByEmail(String email);
    @Query("SELECT * FROM users WHERE id = :id") User findById(long id);
    @Query("SELECT * FROM users WHERE id = :id") LiveData<User> observeById(long id);
}

@Dao public interface ProductDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) void insertAll(List<Product> products);
    @Query("SELECT * FROM products ORDER BY id") LiveData<List<Product>> observeAll();
    @Query("SELECT * FROM products WHERE id = :id") LiveData<Product> observeById(long id);
    @Query("SELECT * FROM products WHERE id = :id") Product findById(long id);
    @Query("SELECT COUNT(*) FROM products") int count();
}

@Dao public interface DriverDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) void insertAll(List<DeliveryDriver> drivers);
    @Query("SELECT * FROM drivers WHERE available = 1 ORDER BY rating DESC, id") LiveData<List<DeliveryDriver>> observeAvailable();
    @Query("SELECT * FROM drivers WHERE id = :id") LiveData<DeliveryDriver> observeById(long id);
    @Query("SELECT * FROM drivers WHERE id = :id") DeliveryDriver findById(long id);
}

@Dao public interface PrescriptionDao {
    @Insert long insert(Prescription prescription);
    @Delete int delete(Prescription prescription);
    @Query("SELECT * FROM prescriptions WHERE id = :id") Prescription findById(long id);
    @Query("SELECT * FROM prescriptions WHERE userId = :userId ORDER BY createdAt DESC, id DESC") LiveData<List<Prescription>> observeForUser(long userId);
    @Query("SELECT * FROM prescriptions WHERE orderId = :orderId LIMIT 1") LiveData<Prescription> observeForOrder(long orderId);
    @Query("UPDATE prescriptions SET orderId = :orderId WHERE id = :prescriptionId AND orderId IS NULL") int attachToOrder(long prescriptionId, long orderId);
}

@Dao public interface OrderDao {
    @Insert long insert(Order order);
    @Insert void insertItems(List<OrderItem> items);
    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY createdAt DESC, id DESC") LiveData<List<Order>> observeForUser(long userId);
    @Query("SELECT * FROM orders WHERE id = :id") LiveData<Order> observeById(long id);
    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id") LiveData<List<OrderItem>> observeItems(long orderId);
    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id") List<OrderItem> findItems(long orderId);
}
```

### Base de datos

```java
@Database(entities = {User.class, Product.class, DeliveryDriver.class,
        Prescription.class, Order.class, OrderItem.class},
        version = 1, exportSchema = true)
public abstract class BoticariaDatabase extends RoomDatabase {
    public static final String NAME = "boticaria.db";
    public abstract UserDao userDao();
    public abstract ProductDao productDao();
    public abstract DriverDao driverDao();
    public abstract PrescriptionDao prescriptionDao();
    public abstract OrderDao orderDao();
    /** Base en disco (singleton). Al crearse por primera vez siembra los datos
     *  con SeedData.populate en un hilo de fondo propio. */
    public static synchronized BoticariaDatabase getInstance(Context context);
    /** Para pruebas: en memoria, allowMainThreadQueries(), sin semilla. */
    public static BoticariaDatabase inMemory(Context context);
}
```

Versión 1 desde cero: el `applicationId` es nuevo, así que no hay instalaciones
con una base anterior y no hacen falta migraciones. El esquema se
exporta a `app/schemas/` (lo genera la compilación y lo versiona el jefe).

### Semilla (`data.local.SeedData`)

```java
public final class SeedData {
    public static final String DEMO_EMAIL = "ana@demo.boticaria";
    public static final String DEMO_PASSWORD = "demo1234";
    public static List<Product> products();          // los 17 de la tabla, en ese orden
    public static List<DeliveryDriver> drivers();    // los 4 de la tabla
    /** Inserta catálogo, domiciliarios, la usuaria demo y su historial (3 pedidos
     *  entregados con sus líneas y 2 recetas) en una transacción. Idempotente: si
     *  ya hay productos, no hace nada. Las fechas se calculan desde nowMillis. */
    public static void populate(BoticariaDatabase db, PasswordHasher hasher, long nowMillis);
}
```

**Catálogo.** Todo es genérico: sin marcas comerciales, sin laboratorios, sin
nombres de cadenas de droguerías. Descripción de 1 o 2 frases, neutra, sin
dosis ni promesas médicas (ej.: «Analgésico y antipirético de venta libre.
Lee las indicaciones del empaque.»).

| id | Nombre | Presentación | Principio activo | Precio | Categoría | Fórmula | `imageName` | Ilustración |
| ---: | :--- | :--- | :--- | ---: | :--- | :---: | :--- | :--- |
| 1 | Acetaminofén 500 mg | Caja x 10 tabletas | Acetaminofén | 3200 | medicines | no | `img_prod_acetaminofen` | box |
| 2 | Amoxicilina 500 mg | Caja x 21 cápsulas | Amoxicilina | 12900 | medicines | **sí** | `img_prod_amoxicilina` | box |
| 3 | Protector solar FPS 50 | Frasco x 60 ml | — | 38000 | personal_care | no | `img_prod_protector_solar` | bottle |
| 4 | Vitamina C 1 g efervescente | Tubo x 10 tabletas | Ácido ascórbico | 14500 | wellness | no | `img_prod_vitamina_c` | effer |
| 5 | Ibuprofeno 400 mg | Caja x 10 tabletas | Ibuprofeno | 4500 | medicines | no | `img_prod_ibuprofeno` | blister |
| 6 | Loratadina 10 mg | Caja x 10 tabletas | Loratadina | 5800 | medicines | no | `img_prod_loratadina` | blister |
| 7 | Losartán 50 mg | Caja x 30 tabletas | Losartán potásico | 9900 | medicines | **sí** | `img_prod_losartan` | box |
| 8 | Omeprazol 20 mg | Caja x 14 cápsulas | Omeprazol | 6700 | medicines | no | `img_prod_omeprazol` | blister |
| 9 | Sales de rehidratación oral | Caja x 4 sobres | Sales de rehidratación oral | 8400 | medicines | no | `img_prod_suero_oral` | box |
| 10 | Jarabe para la tos | Frasco x 120 ml | Dextrometorfano | 13200 | medicines | no | `img_prod_jarabe_tos` | bottle |
| 11 | Crema dental con flúor | Tubo x 100 ml | Fluoruro de sodio | 7900 | personal_care | no | `img_prod_crema_dental` | tube |
| 12 | Champú anticaspa | Frasco x 400 ml | Piritiona de zinc | 21500 | personal_care | no | `img_prod_champu` | bottle |
| 13 | Gel antibacterial | Frasco x 250 ml | Alcohol etílico 70 % | 9800 | personal_care | no | `img_prod_gel_antibacterial` | bottle |
| 14 | Pañales etapa 3 | Paquete x 30 | — | 41000 | baby | no | `img_prod_panales` | pack |
| 15 | Crema antipañalitis | Tubo x 60 g | Óxido de zinc | 16900 | baby | no | `img_prod_crema_antipanalitis` | tube |
| 16 | Fórmula infantil etapa 1 | Tarro x 400 g | — | 52000 | baby | no | `img_prod_formula_infantil` | box |
| 17 | Multivitamínico | Frasco x 30 tabletas | Vitaminas y minerales | 24900 | wellness | no | `img_prod_multivitaminico` | bottle |

**Domiciliarios** (ficticios; teléfonos de relleno):

| id | Nombre | Teléfono | Calificación | Vehículo | Placa | Avatar | Disponible |
| ---: | :--- | :--- | ---: | :--- | :--- | :--- | :---: |
| 1 | Andrés P. | 300 000 0001 | 4.9 | motorcycle | ABC 12D | `img_avatar_1` | sí |
| 2 | Valentina R. | 300 000 0002 | 4.8 | bicycle | — | `img_avatar_2` | sí |
| 3 | Camilo T. | 300 000 0003 | 4.7 | motorcycle | XYZ 34E | `img_avatar_3` | sí |
| 4 | Laura M. | 300 000 0004 | 4.6 | motorcycle | KLM 56F | `img_avatar_4` | sí |

**Usuaria demo:** Ana Gómez · `ana@demo.boticaria` · contraseña `demo1234`
(guardada con `PasswordHasher`) · teléfono `300 000 0000` · dirección
`Cra. 15 # 22-40, apto 302` · `createdAt = now − 60 días`.

**Recetas de la demo** (de Ana):

| id | Título | `imagePath` | `createdAt` | `orderId` |
| ---: | :--- | :--- | :--- | :--- |
| 1 | Medicina general | `drawable:img_rx_demo_1` | now − 14 días | 1038 |
| 2 | Control de tensión | `drawable:img_rx_demo_2` | now − 3 días | null |

Ambas con `consentAccepted = true` y `notes = null`.

**Pedidos de la demo** (ids fijos, así los nuevos siguen desde 1039; todos
entregados porque tienen más de 15 minutos):

| id | createdAt | Domiciliario | Pago | Cupón | Líneas (producto × cantidad) | Subtotal | Desc. | Envío | Total |
| ---: | :--- | ---: | :--- | :--- | :--- | ---: | ---: | ---: | ---: |
| 1027 | now − 35 días | 2 | cash | — | 1 × 2, 4 × 1 | 20900 | 0 | 0 | 20900 |
| 1031 | now − 25 días | 1 | card_terminal | SALUD20 | 3 × 1, 11 × 2 | 53800 | 10760 | 0 | 43040 |
| 1038 | now − 13 días | 3 | cash | — | 2 × 1, 5 × 1 | 17400 | 0 | 5000 | 22400 |

Dirección de todos: la de Ana. Las líneas copian nombre, imagen y precio del
producto.

### Contraseñas (`data.security.PasswordHasher`)

```java
public final class PasswordHasher {
    public static final int DEFAULT_ITERATIONS = 120_000;
    public PasswordHasher();                  // DEFAULT_ITERATIONS
    public PasswordHasher(int iterations);    // las pruebas usan pocas
    /** "pbkdf2-sha256$<iteraciones>$<sal: 16 bytes en hex>$<hash: 32 bytes en hex>", sal de SecureRandom. */
    public String hash(String password);
    /** Usa las iteraciones guardadas en el texto. false si el formato no es válido.
     *  Compara con MessageDigest.isEqual. */
    public boolean verify(String password, String stored);
    /** PBKDF2-HMAC-SHA256 (RFC 8018) sobre javax.crypto.Mac "HmacSHA256"; la contraseña en UTF-8. */
    static byte[] pbkdf2(byte[] password, byte[] salt, int iterations, int keyLengthBytes);
}
```

Se implementa sobre `Mac` porque `SecretKeyFactory "PBKDF2WithHmacSHA256"`
no existe en Android 7 (minSdk 24). Hex en minúsculas, sin `java.util.Base64`
(API 26) ni `android.util.Base64` (no corre en las pruebas JVM).

### Sesión, tema y carrito

```java
public final class SessionStore {             // data.session
    public SessionStore(Context context);      // SharedPreferences "session"
    public long userId();                      // -1 sin sesión
    public void save(long userId);
    public void clear();
}

public final class ThemePrefs {               // data.prefs
    public static final int MODE_SYSTEM = 0, MODE_LIGHT = 1, MODE_DARK = 2;
    public ThemePrefs(Context context);        // SharedPreferences "settings"
    public int mode();                         // MODE_SYSTEM por defecto
    /** Guarda y aplica con AppCompatDelegate.setDefaultNightMode. */
    public void setMode(int mode);
    /** Aplica el modo guardado; se llama en BoticariaApp.onCreate. */
    public void apply();
}

public final class CartStore {                // data.cart · solo hilo principal
    public CartStore();
    public LiveData<List<CartLine>> lines();   // orden en que se agregaron; lista inmutable
    public LiveData<Integer> unitCount();      // suma de cantidades
    public List<CartLine> snapshot();
    /** Suma a la línea si el producto ya está. quantity ≥ 1. */
    public void add(Product product, int quantity);
    public void increment(long productId);
    /** Si la cantidad era 1, quita la línea. */
    public void decrement(long productId);
    public void remove(long productId);
    public void clear();
}
```

### Repositorio (`data.repository`)

```java
public interface Callback<T> {
    void onSuccess(T value);
    void onError(@StringRes int message);      // R.string.error_* listo para mostrar
}

public final class OrderRequest {
    public OrderRequest(List<CartLine> lines, long driverId, String paymentMethod,
                        String couponCode, String address, Long prescriptionId);
    // getters con el mismo nombre que los campos
}

public final class BoticariaRepository {
    public BoticariaRepository(BoticariaDatabase db, SessionStore session, PasswordHasher hasher,
                               Executor io, Executor main, LongSupplier clock);

    // Sesión
    public LiveData<User> currentUser();       // null sin sesión; se actualiza al editar el perfil
    public boolean hasSession();
    public long currentUserId();               // -1 sin sesión
    public void login(String email, String password, Callback<User> callback);
    public void loginDemo(Callback<User> callback);
    public void register(String name, String email, String password, String phone,
                         String address, Callback<User> callback);
    public void updateProfile(String name, String phone, String address, Callback<User> callback);
    public void logout();

    // Catálogo y domiciliarios
    public LiveData<List<Product>> products();
    public LiveData<Product> product(long id);
    public LiveData<List<DeliveryDriver>> drivers();      // solo disponibles
    public LiveData<DeliveryDriver> driver(long id);

    // Recetas (de la sesión actual)
    public LiveData<List<Prescription>> prescriptions();
    public void addPrescription(String title, String imagePath, String notes,
                                Callback<Prescription> callback);
    public void deletePrescription(long prescriptionId, Callback<Void> callback);

    // Pedidos (de la sesión actual)
    public void placeOrder(OrderRequest request, Callback<Order> callback);
    public LiveData<List<Order>> orders();
    public LiveData<Order> order(long id);
    public LiveData<List<OrderItem>> orderItems(long orderId);
    public LiveData<Prescription> prescriptionForOrder(long orderId);
}
```

Reglas del repositorio:

- **Correo:** se recorta y pasa a minúsculas antes de buscar o guardar.
- **Registro:** nombre no vacío, correo con forma `algo@algo.algo`, contraseña
  de 8 caracteres o más, teléfono y dirección no vacíos; correo repetido →
  `error_email_taken`. Al registrarse queda con sesión.
- **Ingreso:** correo inexistente o contraseña errada → el mismo
  `error_invalid_credentials` (no se revela cuál falló).
- **Pedido:** con sesión; líneas no vacías; domiciliario existente y
  disponible; `paymentMethod` válido; dirección no vacía; si alguna línea
  requiere fórmula, `prescriptionId` debe ser de la usuaria y estar libre
  (`orderId == null`). Montos con `CartCalculator.summarize(lines, couponCode)`.
  Pedido, líneas y `attachToOrder` en **una** transacción
  (`db.runInTransaction`). `createdAt = clock`.
- **Borrar receta:** solo si es de la usuaria y no está adjunta a un pedido
  (`error_prescription_in_use`); si `imagePath` es una ruta de archivo, borra
  también el archivo.
- `logout()` limpia la sesión; quien lo llama vacía el carrito.

Errores (`res/values/strings_errors.xml` y `values-es/`): `error_generic`,
`error_invalid_credentials`, `error_email_taken`, `error_invalid_email`,
`error_weak_password`, `error_required_fields`, `error_no_session`,
`error_cart_empty`, `error_driver_unavailable`, `error_invalid_payment`,
`error_address_required`, `error_prescription_required`,
`error_prescription_in_use`.

### Application

```java
public final class BoticariaApp extends Application {
    public static BoticariaApp from(Context context);   // (BoticariaApp) context.getApplicationContext()
    public BoticariaRepository repository();            // perezoso, uno solo
    public CartStore cart();                            // uno solo
    public ThemePrefs themePrefs();
}
```

`onCreate` solo aplica el tema; la base de datos y el repositorio se crean la
primera vez que se piden (Robolectric arranca la app en cada prueba).

## Interfaz

### Navegación

- `MainActivity` es el único contenedor de las pestañas: `R.id.fragmentContainer`
  (`FragmentContainerView`) y `R.id.bottomNavigation` con 5 destinos en este
  orden: `R.id.navigation_catalog`, `R.id.navigation_prescriptions`,
  `R.id.navigation_cart`, `R.id.navigation_orders`, `R.id.navigation_profile`.
  Sin sesión, abre `AuthActivity` y se cierra.
- `AuthActivity` es la entrada sin sesión; al ingresar abre `MainActivity` y se
  cierra. Cerrar sesión abre `AuthActivity` con
  `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`.
- Las pantallas navegan a través de la actividad, nunca con transacciones propias:

```java
package dev.yoner.boticaria.ui;
public interface MainNavigator {                 // lo implementa MainActivity
    /** Selecciona la pestaña y vacía la pila de atrás. */
    void showTab(@IdRes int tabId);
    /** Apila ProductDetailFragment.newInstance(productId) con addToBackStack. */
    void showProductDetail(long productId);
}
// En un fragmento: ((MainNavigator) requireActivity()).showTab(R.id.navigation_orders);

package dev.yoner.boticaria.ui.catalog;
public final class ProductDetailFragment extends Fragment {
    public static ProductDetailFragment newInstance(long productId);
}
```

### Ayudantes compartidos (`dev.yoner.boticaria.ui.common`)

```java
public final class Images {
    /** Id del drawable para "img_prod_x" o "drawable:img_rx_demo_1"; 0 si no
     *  existe o si es una ruta de archivo. */
    public static @DrawableRes int drawableId(Context context, String nameOrPath);
}

public final class Dates {
    /** Fecha corta en el idioma actual: «21 nov 2026» / «Nov 21, 2026»
     *  (DateFormat.getDateInstance(DateFormat.MEDIUM, locale)). */
    public static String shortDate(Context context, long millis);
}

public final class Event<T> {                  // evento de una sola vez en LiveData
    public Event(T content);
    /** El contenido la primera vez; null las siguientes. */
    public T consume();
    public T peek();
}
```

### ViewModels

- Uno por pantalla, `extends AndroidViewModel`; en el constructor toma
  `BoticariaApp.from(application).repository()` y `.cart()`.
- Alcance: `new ViewModelProvider(this)` (el fragmento), salvo
  `CartViewModel`, que usa `requireActivity()` para no perder el domiciliario,
  el pago y el cupón elegidos al cambiar de pestaña.
- Exponen `LiveData` de estado y `LiveData<Event<…>>` para mensajes y
  navegación; nunca guardan `Context` de una actividad ni vistas.
- Combinan fuentes con `MediatorLiveData` o `Transformations`; nada de
  `observeForever` sin quitar en `onCleared`.

### Bordes de pantalla (edge-to-edge)

- `MainActivity` llama `EdgeToEdge.enable(this)`, deja los íconos de la barra
  de estado claros y pinta detrás de ella la vista `R.id.statusBarScrim`
  (alto = inset superior; `?attr/colorPrimary` en claro y
  `?android:attr/colorBackground` en oscuro). El contenedor queda debajo y la
  barra inferior aplica su inset. Con el teclado abierto, el contenedor recibe
  abajo el alto del teclado menos el de la barra inferior.
- Los fragmentos no manejan insets.
- `AuthActivity` maneja los suyos (barras del sistema y teclado).

## Recursos

- **Textos:** inglés en `res/values/strings_<área>.xml` y español en
  `res/values-es/strings_<área>.xml`, con las mismas claves. Cada pantalla es
  dueña de su archivo (`strings_auth.xml`, `strings_catalog.xml`…). En
  `strings.xml` solo quedan `app_name` y los textos compartidos.
- **Colores, tamaños y estilos:** `docs/diseno.md` y el tema (`values/themes.xml`,
  `values/attrs.xml`, `values/dimens.xml`, `values/styles.xml`).
- **Ilustraciones** (`res/drawable/`, vectoriales):
  - `img_prod_*`: 17 productos (tabla del catálogo), lienzo 96 × 96.
  - `img_avatar_1..4`: domiciliarios, lienzo 48 × 48.
  - `img_rx_demo_1`, `img_rx_demo_2`: fórmulas de ejemplo, lienzo 120 × 160.
  - `ic_logo`: el logo (cuadro rojo con cruz blanca).
- **Íconos** (`res/drawable/ic_*.xml`, 24 dp, trazo 1,9, puntas redondeadas,
  `android:tint="?attr/colorControlNormal"` en la raíz y trazos blancos):
  `ic_nav_catalog`, `ic_nav_prescriptions`, `ic_nav_cart`, `ic_nav_orders`,
  `ic_nav_profile`, `ic_search`, `ic_location`, `ic_add`, `ic_remove`,
  `ic_arrow_back`, `ic_chevron_right`, `ic_expand_more`, `ic_camera`,
  `ic_image`, `ic_check`, `ic_shield`, `ic_phone`, `ic_star` (relleno),
  `ic_info`, `ic_coupon`, `ic_cash`, `ic_card_terminal`, `ic_clock`,
  `ic_motorcycle`, `ic_bicycle`, `ic_logout`, `ic_dark_mode`, `ic_delete`,
  `ic_close`, `ic_file`, `ic_bag`.
- **Ícono de la app:** adaptativo en `mipmap-anydpi-v26/ic_launcher.xml` e
  `ic_launcher_round.xml` (fondo `@drawable/ic_launcher_background`, primer
  plano `@drawable/ic_launcher_foreground`, monocromo
  `@drawable/ic_launcher_monochrome`); PNG de respaldo para Android 7 en
  `mipmap-*/ic_launcher.png` (los genera el jefe desde
  `docs/brand/boticaria-icon.svg`).

## Lo que la app no hace

- No usa red: sin permiso `INTERNET`, sin Firebase, sin Retrofit, sin analítica.
- No pide permisos peligrosos: fotos con Photo Picker y cámara con
  `ACTION_IMAGE_CAPTURE` + `FileProvider`; llamada con `ACTION_DIAL`.
- No pide datos de tarjeta: se paga en efectivo o con datáfono al recibir.
- No guarda contraseñas en texto plano ni en `SharedPreferences`.
