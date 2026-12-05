# Brief BT-16 · README profesional (inglés + español), CONTRIBUTING, CHANGELOG y textos de tienda

- **Rama:** `docs/readme` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-docs-readme` · **Base:** `release/v1.0.0`
- **Lee primero:** `AGENTS.md`, `docs/diseno.md`, `docs/arquitectura.md`, `LICENSE`, `app/build.gradle.kts`, `gradle/libs.versions.toml`.
- **Objetivo:** que el GitHub de Boticaria quede al nivel de proyectos como NewPipe: README claro, visual y completo, en inglés (`README.md`) y español (`README.es.md`).
- **Ejemplo terminado para imitar la calidad (no copiar el contenido):** https://github.com/y0ner/folio (README.md, README.es.md, CONTRIBUTING.md, CHANGELOG.md, fastlane/). No tienes red: guíate por la estructura descrita aquí.

## Datos del proyecto (el jefe los llena; el agente NO inventa nada)

- **Nombre / paquete / versión:** Boticaria · `dev.yoner.boticaria` · **1.0.0** (`versionCode` 1, en `app/build.gradle.kts`).
- **Repo:** `https://github.com/y0ner/boticaria` · **Licencia:** MIT (archivo `LICENSE`, © 2026 Yoner Isaza).
- **Qué es:** app Android de código abierto de una droguería de barrio a domicilio. Es una **demostración**: funciona sin internet, los pedidos no llegan a ninguna droguería real y el estado avanza solo con el tiempo.
- **Funciones verificadas en un celular real** (Xiaomi, Android 16, APK release):
  - Ingreso con la cuenta demo en un toque (`ana@demo.boticaria` / `demo1234`) o registro; errores en el campo que corresponde; los datos sobreviven al girar.
  - Catálogo de 17 productos de ejemplo (Medicamentos, Cuidado personal, Bienestar, Bebés), búsqueda por nombre o principio activo, filtros por categoría, insignia «Fórmula» en los que la piden, detalle del producto con cantidad.
  - Carrito: cupones `BOTICARIA10` (10 %), `SALUD20` (20 %), `BIENVENIDA15` (15 %), `AHORRO5` (5 %); domicilio de $ 5.000, gratis desde 3 unidades; elección entre 4 domiciliarios de ejemplo (foto, calificación y vehículo: moto o bicicleta); pago en efectivo o datáfono al recibir (nunca pide datos de tarjeta); dirección de entrega.
  - Fórmula médica: con un producto que la pide, el pedido exige elegir una fórmula disponible.
  - Recetas: foto con la cámara (`TakePicture` + `FileProvider`) o el selector de fotos de Android, **sin pedir permisos**; copia reducida (lado mayor 1600 px, JPEG 85) y orientada por EXIF, guardada solo en el almacenamiento privado; consentimiento explícito (Ley 1581 de 2012); estados Disponible, Adjunta al pedido #N y Usada.
  - Pedidos: el activo avanza solo Recibido (0–2 min) → Preparado (2–5) → En camino (5–15) → Entregado (15+), con minutos estimados, domiciliario y botón de llamada que abre el marcador (`ACTION_DIAL`, sin permiso de llamadas); historial con el detalle de cada pedido (líneas, subtotal, descuento, domicilio, total, pago, dirección, domiciliario, fórmula).
  - Perfil: editar nombre, teléfono y dirección; tema Automático, Claro u Oscuro; «Acerca de»; cerrar sesión con confirmación (vacía el carrito).
  - Español e inglés según el idioma del celular; áreas táctiles de 48 dp y descripciones para TalkBack.
- **Requisitos:** Android 7.0+ (minSdk 24; targetSdk 36) · **Tamaño de la APK:** 1,9 MB (en inglés 1.9 MB; 2.032.694 bytes) (una sola APK para todos los procesadores: no tiene código nativo).
- **Permisos y por qué:** ninguno peligroso y **sin `INTERNET`**. El manifiesto solo declara un `FileProvider` privado (para que la app de cámara escriba la foto) y una consulta `<queries>` de `IMAGE_CAPTURE` (para saber si hay app de cámara). Copias de seguridad y transferencia entre dispositivos desactivadas.
- **Seguridad:** contraseñas con PBKDF2-HMAC-SHA256 (sal aleatoria, 120.000 iteraciones), formato `pbkdf2-sha256$<iter>$<sal>$<hash>`.
- **Stack:** Java 11 · Android Gradle Plugin 9.0.1 · Gradle 9.1.0 · compileSdk 36 · Material Components 1.14.0 · AppCompat 1.7.1 · ConstraintLayout 2.2.1 · Room 2.6.1 (SQLite, esquema exportado en `app/schemas/`) · Lifecycle 2.8.2 (ViewModel + LiveData) · ExifInterface 1.4.2 · ViewBinding · R8 en release. Pruebas: JUnit 4.13.2, Robolectric 4.18.1, Room testing, Arch Core testing (172 pruebas unitarias; lint sin advertencias).
- **Arquitectura** (resume `docs/arquitectura.md`): MVVM; una `MainActivity` con 5 pestañas (fragmentos) + `AuthActivity`; un `ViewModel` por pantalla; `BoticariaRepository` como única puerta a los datos (Room en un ejecutor de fondo, resultados en el hilo principal); dominio en Java puro y probado (`CartCalculator`, `Coupons`, `OrderStatusSimulator`, `PrescriptionState`, `Money`); `SeedData` siembra los datos de ejemplo; `PrescriptionImages` maneja las fotos. Diagrama sencillo en texto o tabla (sin imágenes externas).
- **Firma de la APK:** SHA-256 `8D:C8:4E:CC:F3:E5:47:0F:2D:F9:C0:E5:A1:90:8C:E5:2D:77:CB:15:11:66:DA:3F:E2:35:EA:B0:48:63:EC:51` (certificado `CN=Boticaria, OU=y0ner, C=CO`).
- **Descarga:** `https://github.com/y0ner/boticaria/releases/latest` (archivo `boticaria-v1.0.0.apk`; enlace directo `https://github.com/y0ner/boticaria/releases/latest/download/boticaria-v1.0.0.apk`).
- **Sitio web:** `https://boticaria-app.vercel.app` (su código está en `website/`).
- **Compilar:** `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`, `./gradlew lintDebug`; release firmada: `key.properties` en la raíz del repo (ignorado por git) con `storeFile`, `storePassword`, `keyAlias`, `keyPassword` y `./gradlew assembleRelease` (sin `key.properties` se firma con la clave debug y Gradle lo avisa). JDK 17 o superior (la CI usa 21).
- **Cómo se hizo:** un agente jefe (Claude Code) escribió el diseño (`docs/diseno.md`), los contratos (`docs/arquitectura.md`) y los briefs (`docs/agentes/briefs/`); agentes de Gemini implementaron cada tarea en su propia rama y worktree, por oleadas (datos y dominio → pantallas → release y accesibilidad); el jefe revisó, compiló, corrió las pruebas, abrió un PR por tarea y probó cada versión en un celular real antes de fusionar.

## Imágenes (rutas fijas; el jefe las genera)

- `fastlane/metadata/android/en-US/images/icon.png` (512 px) y `featureGraphic.png` (1024×500).
- `fastlane/metadata/android/en-US/images/phoneScreenshots/1.png … 8.png` en este orden: 1 catálogo (claro), 2 detalle de producto, 3 carrito con cupón y fórmula, 4 seguimiento del pedido, 5 recetas médicas, 6 perfil, 7 ingreso con la cuenta demo, 8 catálogo en oscuro.
- `docs/screenshots/` trae extras en oscuro (`carrito-oscuro.png`, `pedidos-oscuro.png`).

## Archivos permitidos

- `README.md`, `README.es.md` (**nuevo**), `CONTRIBUTING.md` (**nuevo**), `CHANGELOG.md` (**nuevo**, Keep a Changelog)
- `fastlane/metadata/android/{en-US,es-ES}/{title.txt,short_description.txt,full_description.txt,changelogs/1.txt}` (**nuevos**)

## Qué hacer

1. **README** (estructura tipo NewPipe, sobria):
   - Encabezado HTML centrado: ícono (`fastlane/.../icon.png`, ancho 120), `<h2>` Boticaria, `<h4>` frase corta.
   - Botón shields.io grande «Download APK» (`style=for-the-badge`, color `D32F3A`) al enlace directo. Insignias **solo reales**: release (`github/v/release/y0ner/boticaria`), licencia MIT, Android 7.0+ (API 24), Java, «offline», «no tracking». **Prohibido:** emojis, banners `capsule-render`, insignias de servicios que el proyecto no usa (F-Droid, Weblate, chat, Play Store, visitas, estrellas).
   - Selector de idioma `English · [Español](README.es.md)`.
   - Barra de anclas separada por `&bull;` (Screenshots · Description · Features · Download · Privacy · Self-hosting · Architecture · Building · Contributing · License) y segunda barra (Website · Releases · Changelog).
   - Línea visible: «Current version: **1.0.0** — [release notes](CHANGELOG.md)».
   - `## Screenshots`: gráfico destacado y las 8 capturas a ancho 200 en filas de 4.
   - `## Description` (deja claro que es una demo sin droguería real).
   - `## Features`: **tabla** (Área | Qué hace) con catálogo, carrito, fórmula, recetas, pedidos, perfil, idiomas y accesibilidad.
   - `## Download & installation` con la cuenta demo y `### APK signing certificate` (la huella en bloque de código y cómo comprobarla con `apksigner verify --print-certs`).
   - `## Privacy` (sin internet, sin permisos peligrosos, consentimiento, sin copias de seguridad, PBKDF2).
   - `## Self-hosting`: no hay servidor que montar; para tener tu propia versión: fork, tu propia clave (`keytool -genkeypair …`), `key.properties`, `assembleRelease`; cambiar los datos de ejemplo en `SeedData`; y publicar tu copia de la web (`website/` es HTML estático: Vercel, Netlify o GitHub Pages).
   - `## Architecture` (tabla de paquetes + flujo de datos) y `## Tech stack` con las versiones reales.
   - `## Building from source`, `## How it was built`, `## Contributing`, `## Third-party` (AndroidX, Material y Room con Apache-2.0; la web usa Bricolage Grotesque, SIL OFL 1.1), `## License`.
2. `README.es.md`: misma estructura, traducción natural (no literal).
3. `CONTRIBUTING.md` (ramas `dev` → `main`, un PR por cambio, `./gradlew testDebugUnitTest lintDebug` antes del PR, `tool/verificar.sh`, reglas de `docs/diseno.md`: sin colores ni textos fijos, EN/ES, 48 dp), `CHANGELOG.md` (`## [1.0.0] - 2026-12-04` con Added y Fixed: el Fixed incluye lo corregido en las pruebas en el celular: el botón del aviso salía lila, las tarjetas salían rosadas en claro, el ícono de error tapaba el ojo de la contraseña, el botón del aviso no tenía contraste suficiente en oscuro y la app se cerraba al pedir un medicamento con fórmula sin elegirla) y textos fastlane (`title.txt` = `Boticaria`; `short_description` ≤ 80 caracteres; `full_description` ≤ 4000; `changelogs/1.txt` ≤ 500) en en-US y es-ES.
4. Verifica que las anclas coincidan con los encabezados reales (GitHub: minúsculas, espacios → `-`, quita `&`).

## Criterios de aceptación

- [ ] `git diff --stat release/v1.0.0` solo muestra archivos permitidos.
- [ ] `wc -m fastlane/metadata/android/*/short_description.txt` ≤ 80; `full_description.txt` ≤ 4000; `changelogs/1.txt` ≤ 500.
- [ ] Ningún dato inventado: cada función y número sale de este brief o del código.
- [ ] `grep -nP "[\x{1F300}-\x{1FAFF}\x{2600}-\x{27BF}]" README*.md CONTRIBUTING.md CHANGELOG.md` y `grep -n "TODO\|lorem\|example.com\|capsule-render" README*.md CONTRIBUTING.md CHANGELOG.md` sin resultados.
