<div align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="120" alt="Ícono de Boticaria">
  <h2>Boticaria</h2>
  <h4>Demo de droguería de barrio a domicilio para Android</h4>

  <p>
    <a href="https://github.com/y0ner/boticaria/releases/latest/download/boticaria-v1.0.0.apk">
      <img src="https://img.shields.io/badge/Descargar_APK-D32F3A?style=for-the-badge&logo=android&logoColor=white" alt="Descargar APK">
    </a>
  </p>

  <p>
    <a href="https://github.com/y0ner/boticaria/releases/latest"><img src="https://img.shields.io/github/v/release/y0ner/boticaria?color=D32F3A" alt="Versión"></a>
    <a href="LICENSE"><img src="https://img.shields.io/github/license/y0ner/boticaria" alt="Licencia MIT"></a>
    <img src="https://img.shields.io/badge/Android-7.0%2B_(API_24)-3DDC84" alt="Android 7.0+ (API 24)">
    <img src="https://img.shields.io/badge/Java-11-ED8B00" alt="Java 11">
    <img src="https://img.shields.io/badge/Modo-Sin_conexi%C3%B3n-166B42" alt="Sin conexión">
    <img src="https://img.shields.io/badge/Privacidad-Sin_rastreo-166B42" alt="Sin rastreo">
  </p>

  <p><a href="README.md">English</a> &bull; Español</p>

  <p>
    <a href="#capturas">Capturas</a> &bull;
    <a href="#descripción">Descripción</a> &bull;
    <a href="#funciones">Funciones</a> &bull;
    <a href="#descarga-e-instalación">Descarga</a> &bull;
    <a href="#privacidad">Privacidad</a> &bull;
    <a href="#autoalojamiento">Autoalojamiento</a> &bull;
    <a href="#arquitectura">Arquitectura</a> &bull;
    <a href="#compilación">Compilación</a> &bull;
    <a href="#cómo-contribuir">Cómo contribuir</a> &bull;
    <a href="#licencia">Licencia</a>
  </p>

  <p>
    <a href="https://boticaria-app.vercel.app">Sitio web</a> &bull;
    <a href="https://github.com/y0ner/boticaria/releases">Versiones</a> &bull;
    <a href="CHANGELOG.md">Registro de cambios</a>
  </p>
</div>

Versión actual: **1.0.0** — [notas de la versión](CHANGELOG.md)

## Capturas

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="720" alt="Gráfico destacado de Boticaria">
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="Catálogo en tema claro">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="Detalle de producto">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Carrito con cupón y fórmula">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="200" alt="Seguimiento del pedido">
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="200" alt="Recetas médicas">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="200" alt="Perfil y ajustes">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="200" alt="Ingreso con la cuenta demo">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="200" alt="Catálogo en tema oscuro">
</p>

<details>
<summary>Más capturas en tema oscuro</summary>
<p align="center">
  <img src="docs/screenshots/carrito-oscuro.png" width="200" alt="Carrito en tema oscuro">
  <img src="docs/screenshots/pedidos-oscuro.png" width="200" alt="Pedidos en tema oscuro">
</p>
</details>

## Descripción

**Boticaria** es una aplicación Android de código abierto de una droguería de barrio a domicilio. Todo funciona de manera local en el celular con SQLite (Room): no hay servidor, no pide acceso a internet ni crea cuentas en la nube.

> **Aplicación de demostración:** Los pedidos no llegan a ninguna droguería real y su estado avanza solo con el paso del tiempo. Todo el catálogo, los domiciliarios y las descripciones son genéricos y ficticios, sin consejos médicos ni dosis.

## Funciones

| Área | Qué hace |
| :--- | :--- |
| **Ingreso y demo** | Acceso en un toque con la cuenta demo (`ana@demo.boticaria` / `demo1234`) o registro local; validación de errores en el campo correspondiente (conservando el botón para mostrar la contraseña); los datos sobreviven al girar la pantalla. |
| **Catálogo** | 17 productos de ejemplo en 4 categorías (Medicamentos, Cuidado personal, Bienestar, Bebés), búsqueda por nombre o principio activo insensible a tildes, filtros por categoría, insignia «Fórmula» en los que requieren receta y vista de detalle con selector de cantidad. |
| **Carrito y pago** | Cupones `BOTICARIA10` (10 %), `SALUD20` (20 %), `BIENVENIDA15` (15 %) y `AHORRO5` (5 %); domicilio de `$ 5.000`, gratis desde 3 unidades; elección entre 4 domiciliarios de ejemplo con foto, calificación y vehículo (moto o bicicleta); pago en efectivo o datáfono al recibir (nunca pide datos de tarjeta); dirección de entrega editable. |
| **Fórmula médica** | Si el carrito incluye algún medicamento que la requiere, el pedido exige elegir una fórmula médica disponible antes de confirmar. |
| **Recetas** | Foto con la cámara (`TakePicture` + `FileProvider`) o selector de fotos de Android **sin pedir permisos peligrosos**; copia reducida (lado mayor de 1600 px, JPEG 85), orientada según EXIF y guardada solo en almacenamiento privado; consentimiento explícito (Ley 1581 de 2012); estados Disponible, Adjunta al pedido #N y Usada. |
| **Pedidos** | El pedido activo avanza solo con el tiempo: Recibido (0–2 min) → Preparado (2–5 min) → En camino (5–15 min) → Entregado (15+ min), con minutos estimados, tarjeta del domiciliario y botón de llamada (`ACTION_DIAL`, sin permiso de llamadas); historial completo con líneas, subtotal, descuento, domicilio, total, pago, dirección, domiciliario y fórmula adjunta. |
| **Perfil y tema** | Editar nombre, teléfono y dirección de entrega; cambiar el tema entre Automático, Claro u Oscuro; diálogo «Acerca de Boticaria»; cerrar sesión con confirmación (vacía el carrito actual). |
| **Idiomas y accesibilidad** | Español e inglés según el idioma del celular; áreas táctiles de al menos 48 dp, encabezados semánticos, regiones en vivo y descripciones para TalkBack. |

## Descarga e instalación

1. Descarga la APK más reciente (`boticaria-v1.0.0.apk`, **1,9 MB** / 2.032.694 bytes) desde [GitHub Releases](https://github.com/y0ner/boticaria/releases/latest) o mediante el enlace directo:
   - [boticaria-v1.0.0.apk](https://github.com/y0ner/boticaria/releases/latest/download/boticaria-v1.0.0.apk)
2. Requiere **Android 7.0 o superior** (`minSdk` 24, `targetSdk` 36). Es una única APK para todos los procesadores, ya que no incluye código nativo.
3. Instala la APK en tu celular (habilita orígenes desconocidos en el navegador o gestor de archivos si Android lo solicita).
4. Abre Boticaria y toca **Entrar con la cuenta demo** (o usa `ana@demo.boticaria` / `demo1234`), o crea una cuenta local nueva.

### Certificado de firma de la APK

Las versiones oficiales están firmadas con el certificado `CN=Boticaria, OU=y0ner, C=CO`. Puedes comprobar la autenticidad del archivo con `apksigner` (Android SDK Build-Tools):

```bash
apksigner verify --print-certs boticaria-v1.0.0.apk
```

Huella SHA-256 esperada:

```text
8D:C8:4E:CC:F3:E5:47:0F:2D:F9:C0:E5:A1:90:8C:E5:2D:77:CB:15:11:66:DA:3F:E2:35:EA:B0:48:63:EC:51
```

## Privacidad

Boticaria está pensada para que ningún dato salga del teléfono:

- **Sin conexión:** El manifiesto no declara el permiso `INTERNET` y la app no usa librerías de red, analítica, reportes de fallos ni anuncios.
- **Sin permisos peligrosos:** No solicita `CAMERA`, `READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE` ni `CALL_PHONE`. Para elegir imágenes usa el selector de fotos de Android; para la cámara usa `ACTION_IMAGE_CAPTURE` junto a un `FileProvider` privado (`${applicationId}.archivos` en `cacheDir/camara/`) y una consulta `<queries>` de `IMAGE_CAPTURE`; y el botón de llamar abre el marcador con `ACTION_DIAL`.
- **Consentimiento y almacenamiento privado:** Las fotos de fórmulas médicas se guardan en el almacenamiento privado de la app (`filesDir/recetas/`) solo tras aceptar el consentimiento explícito (Ley 1581 de 2012).
- **Respaldos y transferencias desactivados:** `android:allowBackup="false"` bloquea copias en Android 7–11, y `data_extraction_rules.xml` excluye `root`, `file`, `database`, `sharedpref` y `external` tanto en `<cloud-backup>` como en `<device-transfer>` en Android 12+.
- **Contraseñas protegidas:** Nunca se guardan en texto plano ni en `SharedPreferences`. Se cifran con **PBKDF2-HMAC-SHA256** (`javax.crypto.Mac`), sal aleatoria de 16 bytes (`SecureRandom`) y **120.000 iteraciones** en formato `pbkdf2-sha256$<iteraciones>$<sal>$<hash>`, verificando en tiempo constante con `MessageDigest.isEqual`.
- **Sin datos bancarios:** El pago simulado es en efectivo o datáfono al recibir; nunca se piden números de tarjeta.

## Autoalojamiento

No hay ningún servidor que montar ni mantener. Para tener tu propia versión personalizada:

1. **Haz un fork del repositorio** y ajusta los productos, domiciliarios o la cuenta demo en [`SeedData.java`](app/src/main/java/dev/yoner/boticaria/data/local/SeedData.java) (y los cupones en [`Coupons.java`](app/src/main/java/dev/yoner/boticaria/domain/Coupons.java)).
2. **Genera tu propia clave de firma**:
   ```bash
   keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias boticaria
   ```
3. **Crea el archivo `key.properties`** en la raíz del repositorio (ignorado por git):
   ```properties
   storeFile=/home/tu-usuario/claves/release.jks
   storePassword=tu-contraseña-almacen
   keyAlias=boticaria
   keyPassword=tu-contraseña-clave
   ```
   Usa la ruta absoluta del keystore y guárdalo fuera del repositorio.
4. **Compila la APK de release firmada**:
   ```bash
   ./gradlew assembleRelease
   ```
5. **Publica tu copia de la web (opcional):** La carpeta `website/` contiene HTML estático listo para desplegar en Vercel, Netlify o GitHub Pages.

## Arquitectura

Boticaria sigue el patrón **MVVM** con dependencias unidireccionales (`ui` → `data` → `domain`) y una única puerta de acceso a los datos locales:

```text
AuthActivity / MainActivity (5 pestañas + ProductDetailFragment)
        │  observa LiveData<Estado> y LiveData<Event>
        ▼
  ViewModels de pantalla (uno por pantalla; CartViewModel vive en MainActivity)
        │
        ├──▶ CartStore (carrito en memoria, hilo principal)
        └──▶ BoticariaRepository (puerta única hacia los datos locales)
                  ├──▶ ejecutor io: DAOs de Room (SQLite), PasswordHasher, PrescriptionImages
                  ├──▶ ejecutor main: entrega resultados por Callback<T> a la UI
                  └──▶ domain/ (Java puro: Money, Coupons, TextMatcher, CartCalculator,
                                OrderStatusSimulator, PrescriptionState)
```

| Paquete | Responsabilidad |
| :--- | :--- |
| `dev.yoner.boticaria` | `BoticariaApp` (instancias compartidas perezosas y tema) y `MainActivity` (barra inferior, borde a borde y `MainNavigator`). |
| `dev.yoner.boticaria.domain` | Reglas de negocio en Java puro (sin `android.*`): `Money`, `Coupons`, `TextMatcher`, `CartLine`, `CartSummary`, `CartCalculator`, `OrderStage`, `OrderStatusSimulator`, `PrescriptionState`. |
| `dev.yoner.boticaria.data.model` | Entidades de Room: `User`, `Product`, `DeliveryDriver`, `Prescription`, `Order`, `OrderItem`. |
| `dev.yoner.boticaria.data.local` | `BoticariaDatabase` (SQLite con Room, esquema exportado en `app/schemas/`), DAOs y `SeedData`. |
| `dev.yoner.boticaria.data.security` | `PasswordHasher` (PBKDF2-HMAC-SHA256 sobre `Mac`). |
| `dev.yoner.boticaria.data.session` | `SessionStore` (`SharedPreferences` para la sesión activa). |
| `dev.yoner.boticaria.data.prefs` | `ThemePrefs` (`MODE_SYSTEM`, `MODE_LIGHT`, `MODE_DARK`). |
| `dev.yoner.boticaria.data.cart` | `CartStore` (carrito en memoria observado con `LiveData`). |
| `dev.yoner.boticaria.data.images` | `PrescriptionImages` (URIs con `FileProvider`, rotación EXIF, reducción a 1600 px JPEG y borrado seguro). |
| `dev.yoner.boticaria.data.repository` | `BoticariaRepository`, `Callback<T>` y `OrderRequest`. |
| `dev.yoner.boticaria.ui.*` | Pantallas (`auth`, `catalog`, `cart`, `prescription`, `orders`, `profile`, `common`) con Fragmentos/Actividades, ViewModels y `ListAdapter`s. |

## Stack tecnológico

| Componente | Versión / Detalle |
| :--- | :--- |
| Lenguaje | Java 11 (compila con JDK 17 o superior; la CI usa JDK 21) |
| SDK de Android | `minSdk` 24 (Android 7.0) · `compileSdk` 36 · `targetSdk` 36 |
| Compilación | Android Gradle Plugin `9.0.1` · Gradle `9.1.0` |
| Interfaz | Material Components `1.14.0` · AppCompat `1.7.1` · Activity `1.13.0` · ConstraintLayout `2.2.1` · ViewBinding |
| Persistencia e imagen | Room `2.6.1` · Lifecycle `2.8.2` (`ViewModel` + `LiveData`) · ExifInterface `1.4.2` |
| Optimización release | R8 para ofuscación y reducción de código/recursos (`keep.xml` protege las imágenes dinámicas) |
| Pruebas y análisis | JUnit `4.13.2` · Robolectric `4.18.1` · AndroidX Test Core `1.7.0` · Arch Core Testing `2.2.0` · Room Testing `2.6.1` (172 pruebas unitarias; `lintDebug` sin advertencias) |

## Compilación

**Requisitos:** JDK 17 o superior (la CI usa JDK 21) y Android SDK 36.

```bash
git clone https://github.com/y0ner/boticaria.git
cd boticaria

# Compilar APK de depuración
./gradlew assembleDebug

# Correr las 172 pruebas unitarias y lint
./gradlew testDebugUnitTest lintDebug

# Compilar APK de release (si falta key.properties firma con la clave debug y Gradle avisa)
./gradlew assembleRelease
```

Para firmar la versión de release con tu clave oficial, crea `key.properties` en la raíz del proyecto con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`.

## Cómo se construyó

Boticaria se desarrolló siguiendo un flujo de agente jefe y trabajadores en paralelo:

- Un agente jefe (Claude Code) redactó la guía visual ([`docs/diseno.md`](docs/diseno.md)), los contratos técnicos ([`docs/arquitectura.md`](docs/arquitectura.md)) y los briefs de trabajo ([`docs/agentes/briefs/`](docs/agentes/briefs/)).
- Agentes de Gemini implementaron cada tarea de forma aislada en su propia rama y *worktree*, divididos en oleadas (persistencia y dominio → pantallas → release, accesibilidad y tema).
- El agente jefe revisó, compiló y probó cada tarea y la fusionó en `dev` con su propio Pull Request; la app integrada y la APK release firmada se probaron en un celular Xiaomi real (Android 16) antes de publicar.

## Cómo contribuir

Las contribuciones son bienvenidas. Lee [CONTRIBUTING.md](CONTRIBUTING.md) antes de abrir un Pull Request para seguir el flujo de ramas (`dev` → `main`), las revisiones (`tool/verificar.sh`), las reglas de diseño, la paridad inglés/español y los criterios de accesibilidad.

## Terceros

- **Librerías de AndroidX** (AppCompat, Activity, ConstraintLayout, Lifecycle, ExifInterface, Room) y **Material Components para Android** — bajo licencia Apache 2.0.
- **Tipografía de la web:** [Bricolage Grotesque](https://github.com/ateliertriay/bricolage) usada en `website/` — bajo licencia SIL Open Font License 1.1.

## Licencia

Boticaria es software libre bajo licencia **MIT** — © 2026 Yoner Isaza. Consulta el archivo [`LICENSE`](LICENSE) para más detalles.
