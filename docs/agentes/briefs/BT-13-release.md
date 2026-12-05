# Brief BT-13 · APK release: R8, recursos limpios y respaldo

- **Rama:** `feat/bt-13-release` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-13-release`
- **Rama base:** `chore/oleada-3` · **Verificación:** `tool/verificar.sh chore/oleada-3`
- **Lee primero:** `AGENTS.md` y `docs/arquitectura.md` (sección de recursos e `Images.drawableId`).
- **Objetivo:** que la APK release salga pequeña y ofuscada con R8 sin perder ninguna imagen, sin recursos heredados de la versión vieja, con la versión 1.0.0 y sin copias de seguridad de datos de salud.

## Contexto (por qué)

`./gradlew lintDebug` sobre `chore/oleada-3` reporta 51 `UnusedResources`. Hay de dos clases:

- **Basura heredada** (de la app vieja con Firebase): `drawable/app_logo.xml`, `bg_badge_offline.xml`, `bg_badge_online.xml`, `bg_badge_warn.xml`, `bg_button_primary.xml`, `bg_card.xml`, `bg_circle_tonal.xml`, `bg_rounded_card.xml`, `bg_search_bar.xml`, `ic_baby.xml`, `ic_bicycle.xml`, `ic_cart.xml`, `ic_catalog.xml`, `ic_motorcycle.xml`, `ic_orders.xml`, `ic_personal_care.xml`, `ic_prescription.xml`, `ic_profile.xml`; en `values/colors.xml` los colores `black`, `white`, `gray_text_dark`, `gray_text_muted`, `gray_border`, `gray_background`, `red_light`, `yellow_light`, `green_online`, `green_online_dark`, `red_offline`, `orange_pending`; en `values/styles.xml` los estilos `Widget.Boticaria.Badge.Warn` y `Widget.Boticaria.Badge.Neutral`.
- **Falsos positivos:** `img_prod_*`, `img_avatar_*` e `img_rx_demo_*` se cargan **por nombre** desde la base (`Images.drawableId(context, nombre)` usa `getIdentifier`). Lint no lo ve. Si se activa `shrinkResources` sin protegerlos, la APK release se queda sin fotos de productos ni avatares.

El manifiesto tiene `allowBackup="true"` con `backup_rules.xml` y `data_extraction_rules.xml` de plantilla (con `TODO`). La app guarda fórmulas médicas: no deben salir del celular.

## Archivos permitidos

- `app/build.gradle.kts` (solo `defaultConfig.versionName`, el bloque `buildTypes.release` y un bloque `lint { }` nuevo)
- `app/proguard-rules.pro`
- `app/src/main/res/raw/keep.xml` (**nuevo**)
- Los drawables heredados listados arriba (**se borran**; antes de borrar cada uno, comprueba con `grep -rn "<nombre>" app/src` que nadie lo usa)
- `app/src/main/res/values/colors.xml`, `app/src/main/res/values-night/colors.xml` (solo quitar los colores listados, si existen ahí)
- `app/src/main/res/values/styles.xml` (solo quitar los dos estilos listados)
- `app/src/main/AndroidManifest.xml` (solo los atributos de respaldo de `<application>`)
- `app/src/main/res/xml/backup_rules.xml` (**se borra**), `app/src/main/res/xml/data_extraction_rules.xml`
- `.github/workflows/android.yml`
- `app/src/test/java/dev/yoner/boticaria/ReleaseResourcesTest.java` (**nuevo**)

## Qué hacer

1. **`keep.xml`:** `<resources xmlns:tools="http://schemas.android.com/tools" tools:keep="@drawable/img_prod_*,@drawable/img_avatar_*,@drawable/img_rx_demo_*" />` con un comentario en español que diga por qué (se cargan por nombre).
2. **Release en `app/build.gradle.kts`:** `isMinifyEnabled = true`, `isShrinkResources = true`, los mismos `proguardFiles`. No agregues firma: la pone el jefe en otro commit.
3. **`versionName = "1.0.0"`** (`versionCode` sigue en 1).
4. **`proguard-rules.pro`:** borra los ejemplos comentados de la plantilla y deja solo reglas necesarias y comentadas en español. Room, Lifecycle y Material traen sus propias reglas de consumidor; no copies reglas genéricas. Conserva los nombres de las entidades de Room solo si hace falta (no hace falta con el procesador de anotaciones; explica en tu respuesta qué decidiste).
5. **Bloque `lint { }`:** `abortOnError = true`, `checkDependencies = false`, `disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "OldTargetApi")` con un comentario: las versiones se actualizan a mano, no en CI.
6. **Respaldo:** en `<application>`, `android:allowBackup="false"`, quita `android:fullBackupContent` y borra `backup_rules.xml`. Deja `android:dataExtractionRules="@xml/data_extraction_rules"` y escribe ese archivo sin comentarios de plantilla, excluyendo `root`, `file`, `database`, `sharedpref` y `external` tanto en `<cloud-backup>` como en `<device-transfer>`, con un comentario corto en español (las fórmulas médicas y la sesión no salen del celular).
7. **Borra** los recursos heredados listados (drawables, colores y estilos), uno por uno tras comprobar con `grep` que nada los usa. Si alguno sí se usa, no lo borres y dilo en tu respuesta.
8. **CI:** en `.github/workflows/android.yml` el paso de compilar pasa a `./gradlew assembleDebug testDebugUnitTest lintDebug assembleRelease --stacktrace`. `assembleRelease` sin firma produce una APK sin firmar: está bien, comprueba que R8 no rompe la compilación.
9. **Prueba `ReleaseResourcesTest`** (Robolectric): para cada producto y cada domiciliario de `SeedData`, `Images.drawableId(context, nombre)` es distinto de 0; y para `img_rx_demo_1` y `img_rx_demo_2` también.

## Criterios de aceptación

- [ ] `grep -n "isMinifyEnabled = true" app/build.gradle.kts` y `grep -n "isShrinkResources = true" app/build.gradle.kts` devuelven una línea cada uno.
- [ ] `test -f app/src/main/res/raw/keep.xml && grep -q "img_prod_\*" app/src/main/res/raw/keep.xml`.
- [ ] `grep -n "allowBackup=\"false\"" app/src/main/AndroidManifest.xml` devuelve una línea y `test ! -e app/src/main/res/xml/backup_rules.xml`.
- [ ] `grep -rn "TODO" app/src/main/res/xml app/proguard-rules.pro` no devuelve nada.
- [ ] Ninguno de los drawables heredados listados existe y `grep -rn "gray_text_dark\|green_online\|red_offline\|orange_pending\|app_logo" app/src` no devuelve nada.
- [ ] `tool/verificar.sh chore/oleada-3` sin fallas.

## Qué comprobará el jefe

`./gradlew assembleRelease lintDebug testDebugUnitTest`, y que la APK release instalada muestre todas las fotos de productos y avatares.
