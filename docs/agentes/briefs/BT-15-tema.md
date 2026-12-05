# Brief BT-15 · Ajustes de tema vistos en el celular

- **Rama:** `feat/bt-15-tema` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-15-tema`
- **Rama base:** `chore/oleada-3` (ya trae BT-13 y BT-14) · **Verificación:** `tool/verificar.sh chore/oleada-3`
- **Lee primero:** `AGENTS.md` y la sección «Color» de `docs/diseno.md`.
- **Objetivo:** que las tarjetas, los diálogos y los avisos (`Snackbar`) se vean con los colores del diseño en claro y en oscuro, que el campo de contraseña conserve el botón de mostrarla cuando tiene error, y que lint quede sin advertencias.

## Contexto (por qué)

Probando la app en un Xiaomi (Android 16) el jefe vio:

1. **Tarjetas rosadas en tema claro** (catálogo, carrito, pedidos, perfil e ingreso). El diseño dice `colorSurface` blanco `#FFFFFF`. Los roles `colorSurfaceContainer*` ya están en blanco: el tinte viene de la **superposición de elevación** de Material 3, que mezcla `colorPrimary` (rojo) en toda superficie con elevación.
2. **El botón de acción del `Snackbar`** («Ver carrito») sale **lila** en claro y en oscuro. El tema no define `colorPrimaryInverse`, `colorSurfaceInverse` ni `colorOnSurfaceInverse`, y Material usa sus valores por defecto (morados).
3. **Contraseña con error:** el ícono «!» de error reemplaza el botón del ojo (`password_toggle`), y ya no se puede mostrar la clave para corregirla.
4. Los íconos de respaldo `drawable/ic_medicine.xml` e `ic_driver.xml` (se muestran si falta la foto de un producto o de un domiciliario: `ProductAdapter`, `CartLineAdapter`, `DriverAdapter`) todavía usan los alias heredados `red_primary` y `yellow_secondary` de `values/colors.xml`.
5. `drawable/ic_motorcycle.xml` e `ic_bicycle.xml` existen (y `DrawablesTest` los exige) pero nadie los usa: lint da `UnusedResources`. La fila del domiciliario solo dice «Moto» o «Bicicleta» en texto.
6. Lint da `DataExtractionRules` en el manifiesto: pide `fullBackupContent` para Android 7–11. Con `android:allowBackup="false"` esas versiones no respaldan nada, así que no hace falta.

## Archivos permitidos

- `app/src/main/res/values/themes.xml`
- `app/src/main/res/values/colors.xml`, `app/src/main/res/values-night/colors.xml`
- `app/src/main/res/layout/activity_auth.xml` (solo el `TextInputLayout` `@+id/passwordLayout`)
- `app/src/main/res/drawable/ic_medicine.xml`, `app/src/main/res/drawable/ic_driver.xml` (solo sus `fillColor`; **no se borran**)
- `app/src/main/res/layout/item_driver.xml` (solo el `TextView` `@+id/txtDriverVehicle`)
- `app/src/main/java/dev/yoner/boticaria/ui/cart/DriverAdapter.java`
- `app/src/main/AndroidManifest.xml` (solo `tools:ignore` en `<application>` y su comentario)
- `app/src/test/java/dev/yoner/boticaria/theme/ThemeTest.java`

## Qué hacer

1. **Superposición de elevación:** en el tema base, `<item name="elevationOverlayEnabled">false</item>`, con un comentario en español: las superficies usan los colores del diseño, no el tinte del primario.
2. **Colores inversos** en `colors.xml` (claro) y `values-night/colors.xml` (oscuro), con el mismo nombre en los dos archivos:
   - `bt_primary_inverse`: claro `#FF6B70`, oscuro `#D32F3A` (el primario del otro tema; contraste ≥ 4,5:1 sobre la superficie inversa);
   - `bt_surface_inverse`: claro `#2B2F36`, oscuro `#ECEEF2`;
   - `bt_on_surface_inverse`: claro `#ECEEF2`, oscuro `#1C2026`.
   
   En `themes.xml`: `colorPrimaryInverse`, `colorSurfaceInverse` y `colorOnSurfaceInverse` apuntando a ellos.
3. **Contraseña:** en `@+id/passwordLayout`, `app:errorIconDrawable="@null"` (el error sigue saliendo en rojo debajo, y el ojo se queda).
4. **Íconos de respaldo:** en `ic_medicine.xml` e `ic_driver.xml` cambia `@color/red_primary` por `@color/bt_primary` y `@color/yellow_secondary` por `@color/bt_secondary_container`. Después borra de `values/colors.xml` los dos alias y su comentario. `grep -rn "red_primary\|yellow_secondary" app/src` debe quedar vacío.
5. **Ícono del vehículo:** en la fila del domiciliario, el texto «Moto»/«Bicicleta» lleva delante su ícono (`ic_motorcycle` o `ic_bicycle`).
   - En `item_driver.xml`, `txtDriverVehicle` pasa a `layout_width="wrap_content"` con `layout_gravity="center_horizontal"`, para que el ícono quede junto al texto y no en el borde. Agrega `android:drawablePadding="@dimen/space_xs"` y `android:gravity="center_vertical"`.
   - En `DriverAdapter`, al poner el texto, elige el ícono con la misma condición que ya elige la cadena. Cárgalo con `AppCompatResources.getDrawable`, aplica `mutate()` y `setBounds(0, 0, s, s)` con `s = getDimensionPixelSize(R.dimen.icon_sm)` (16 dp, igual que la estrella).
   - Ponlo con `TextViewCompat.setCompoundDrawablesRelative(tv, icon, null, null, null)` y tíñelo con `TextViewCompat.setCompoundDrawableTintList` usando `?attr/colorOnSurfaceVariant`, resuelto con `MaterialColors.getColor(view, com.google.android.material.R.attr.colorOnSurfaceVariant)`.
   - El ícono es decorativo: la descripción de la fila no cambia.
6. **Manifiesto:** en `<application>` agrega `tools:ignore="DataExtractionRules"`, con un comentario XML en español encima: con `allowBackup="false"`, Android 7–11 no hace copias, y `data_extraction_rules.xml` cubre Android 12+. `xmlns:tools` ya está declarado.
7. **`ThemeTest`:** agrega pruebas que, con un contexto con el tema de la app (Robolectric, como las que ya hay), resuelvan:
   - `colorPrimaryInverse` = `#FF6B70` en claro y `#D32F3A` con `@Config(qualifiers = "night")`;
   - `elevationOverlayEnabled` = false;
   - `colorSurfaceContainerLow` = `#FFFFFF` en claro.
   
   Los atributos de Material van con su paquete (`com.google.android.material.R.attr.colorPrimaryInverse`, etc.): las clases `R` no son transitivas.

## Criterios de aceptación

- [ ] `grep -n "elevationOverlayEnabled" app/src/main/res/values/themes.xml` devuelve una línea con `false`.
- [ ] `grep -c "Inverse" app/src/main/res/values/themes.xml` da 3 o más.
- [ ] `grep -n "errorIconDrawable" app/src/main/res/layout/activity_auth.xml` devuelve una línea.
- [ ] `grep -rn "red_primary\|yellow_secondary" app/src` sin resultados.
- [ ] `grep -c "ic_motorcycle\|ic_bicycle" app/src/main/java/dev/yoner/boticaria/ui/cart/DriverAdapter.java` da 2 o más.
- [ ] `grep -n "DataExtractionRules" app/src/main/AndroidManifest.xml` devuelve una línea.
- [ ] `tool/verificar.sh chore/oleada-3` sin fallas.

## Qué comprobará el jefe en el celular

Tarjetas blancas en claro, «Ver carrito» en rojo en los dos temas, el ojo visible en la contraseña con error y el ícono de moto o bicicleta junto al vehículo del domiciliario. El jefe correrá `lintDebug`: debe quedar sin advertencias.
