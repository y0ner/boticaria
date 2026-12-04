# Brief BT-15 · Ajustes de tema vistos en el celular

- **Rama:** `feat/bt-15-tema` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-15-tema`
- **Rama base:** `chore/oleada-3` (ya trae BT-13 y BT-14) · **Verificación:** `tool/verificar.sh chore/oleada-3`
- **Lee primero:** `AGENTS.md` y la sección «Color» de `docs/diseno.md`.
- **Objetivo:** que las tarjetas, los diálogos y los avisos (`Snackbar`) se vean con los colores del diseño en claro y en oscuro, y que el campo de contraseña conserve el botón de mostrarla cuando tiene error.

## Contexto (por qué)

Probando la app en un Xiaomi (Android 16) el jefe vio:

1. **Tarjetas rosadas en tema claro** (catálogo, carrito, pedidos, perfil e ingreso). El diseño dice `colorSurface` blanco `#FFFFFF`. Los roles `colorSurfaceContainer*` ya están en blanco: el tinte viene de la **superposición de elevación** de Material 3, que mezcla `colorPrimary` (rojo) en toda superficie con elevación.
2. **El botón de acción del `Snackbar`** («Ver carrito») sale **lila** en claro y en oscuro. El tema no define `colorPrimaryInverse`, `colorSurfaceInverse` ni `colorOnSurfaceInverse`, y Material usa sus valores por defecto (morados).
3. **Contraseña con error:** el ícono «!» de error reemplaza el botón del ojo (`password_toggle`), y ya no se puede mostrar la clave para corregirla.
4. Quedan dos íconos heredados que nadie usa y traen el amarillo viejo: `drawable/ic_medicine.xml` e `ic_driver.xml`, que usan los alias `red_primary` y `yellow_secondary` de `values/colors.xml`.

## Archivos permitidos

- `app/src/main/res/values/themes.xml`
- `app/src/main/res/values/colors.xml`, `app/src/main/res/values-night/colors.xml`
- `app/src/main/res/layout/activity_auth.xml` (solo el `TextInputLayout` `@+id/passwordLayout`)
- `app/src/main/res/drawable/ic_medicine.xml`, `app/src/main/res/drawable/ic_driver.xml` (**se borran** si nadie los usa)
- `app/src/test/java/dev/yoner/boticaria/theme/ThemeTest.java`

## Qué hacer

1. **Superposición de elevación:** en el tema base, `<item name="elevationOverlayEnabled">false</item>`, con un comentario en español: las superficies usan los colores del diseño, no el tinte del primario.
2. **Colores inversos** en `colors.xml` (claro) y `values-night/colors.xml` (oscuro), con el mismo nombre en los dos archivos:
   - `bt_primary_inverse`: claro `#FF6B70`, oscuro `#D32F3A` (el primario del otro tema; contraste ≥ 4,5:1 sobre la superficie inversa);
   - `bt_surface_inverse`: claro `#2B2F36`, oscuro `#ECEEF2`;
   - `bt_on_surface_inverse`: claro `#ECEEF2`, oscuro `#1C2026`.
   
   En `themes.xml`: `colorPrimaryInverse`, `colorSurfaceInverse` y `colorOnSurfaceInverse` apuntando a ellos.
3. **Contraseña:** en `@+id/passwordLayout`, `app:errorIconDrawable="@null"` (el error sigue saliendo en rojo debajo, y el ojo se queda).
4. **Íconos heredados:** comprueba con `grep -rn "ic_medicine\|ic_driver\b" app/src` que nadie los usa y bórralos. Luego comprueba `grep -rn "red_primary\|yellow_secondary" app/src`; si solo quedan sus definiciones en `colors.xml`, quítalas también. Si algo sí los usa, no los borres y dilo.
5. **`ThemeTest`:** agrega pruebas que, con un contexto con el tema de la app (Robolectric, como las que ya hay), resuelvan:
   - `colorPrimaryInverse` = `#FF6B70` en claro y `#D32F3A` con `@Config(qualifiers = "night")`;
   - `elevationOverlayEnabled` = false;
   - `colorSurfaceContainerLow` = `#FFFFFF` en claro.
   
   Los atributos de Material van con su paquete (`com.google.android.material.R.attr.colorPrimaryInverse`, etc.): las clases `R` no son transitivas.

## Criterios de aceptación

- [ ] `grep -n "elevationOverlayEnabled" app/src/main/res/values/themes.xml` devuelve una línea con `false`.
- [ ] `grep -c "Inverse" app/src/main/res/values/themes.xml` da 3 o más.
- [ ] `grep -n "errorIconDrawable" app/src/main/res/layout/activity_auth.xml` devuelve una línea.
- [ ] `test ! -e app/src/main/res/drawable/ic_medicine.xml && test ! -e app/src/main/res/drawable/ic_driver.xml`.
- [ ] `tool/verificar.sh chore/oleada-3` sin fallas.

## Qué comprobará el jefe en el celular

Tarjetas blancas en claro, «Ver carrito» en rojo en los dos temas, y el ojo visible en la contraseña con error.
