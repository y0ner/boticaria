# Brief BT-03 · Tema: colores claro y oscuro, tipografía, formas y componentes

- **Rama:** `feat/bt-03-tema` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-03-tema`
- **Rama base:** `chore/fase-0` · **Verificación:** `tool/verificar.sh chore/fase-0`
- **Lee primero:** `AGENTS.md` y `docs/diseno.md` completo (es la fuente de los valores). Mira las maquetas `docs/diseno/propuesta-1.png` y `propuesta-2.png`.
- **Objetivo:** el sistema de diseño aprobado queda en recursos de Android: un solo tema Material 3 claro/oscuro con los roles de color, atributos propios, tamaños, estilos de texto, estilos de componentes y fondos, para que en la oleada 2 cada pantalla solo los use.

## Contexto (por qué)

- `res/values/themes.xml` hereda de `Theme.Material3.Light.NoActionBar` (sin modo oscuro real), usa amarillo `#FFD400` y pinta `statusBarColor`, que Android 15+ ignora con edge-to-edge.
- `res/values-night/themes.xml` hereda de `DayNight` pero no define colores.
- `res/values/colors.xml` usa `#E51A24` (contraste 4,66:1) y nombres como `gray_text_dark`.
- Los layouts actuales usan `@color/red_primary`, `white`, `black`, `gray_background`, `gray_border`, `gray_text_dark`, `gray_text_muted`, `green_online`, `green_online_dark`, `red_light`, `red_offline`, `orange_pending`, `yellow_secondary`, `yellow_light` y los fondos `bg_badge_offline`, `bg_badge_online`, `bg_button_primary`, `bg_rounded_card` y `bg_search_bar`. **Siguen existiendo** hasta que la oleada 2 cambie esas pantallas: se conservan como alias de los colores nuevos.

Los nombres reales de estilos y atributos de Material Components 1.14.0 están en (solo lectura):
`~/.gradle/caches/9.1.0/transforms/918cb84f27483e4190ce9e7a02cc1fca/transformed/material-1.14.0/res/values/values.xml`.
Búscalos ahí con `grep` antes de usarlos; **no inventes atributos**.

## Archivos permitidos

- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values-night/colors.xml` (**nuevo**)
- `app/src/main/res/values/attrs.xml` (**nuevo**)
- `app/src/main/res/values/themes.xml`
- `app/src/main/res/values-night/themes.xml` (**se borra**)
- `app/src/main/res/values/dimens.xml` (**nuevo**)
- `app/src/main/res/values-night/dimens.xml` (**nuevo**, solo la elevación de tarjetas)
- `app/src/main/res/values/styles.xml` (**nuevo**)
- `app/src/main/res/color/*.xml` (**nuevos**, listas de estados)
- `app/src/main/res/drawable/bg_*.xml` (nuevos y los 5 viejos)
- `app/src/test/java/dev/yoner/boticaria/theme/ThemeTest.java` (**nuevo**)

## Qué hacer

1. **Colores.** En `values/colors.xml` y `values-night/colors.xml`, con prefijo `bt_`, todos los roles de la tabla «Color» de `docs/diseno.md` (`bt_primary`, `bt_on_primary`, `bt_primary_container`, `bt_on_primary_container`, `bt_secondary_container`, `bt_on_secondary_container`, `bt_background`, `bt_surface`, `bt_surface_variant`, `bt_on_surface`, `bt_on_surface_variant`, `bt_text_secondary_strong`, `bt_outline`, `bt_success`, `bt_success_container`, `bt_rating`, `bt_catalog_header`, `bt_on_catalog_header` (`#FFFFFF` claro, `#ECEEF2` oscuro), `bt_error`, `bt_on_error` (`#FFFFFF` claro, `#601410` oscuro)). Solo en `values/colors.xml`, en un bloque comentado «Alias heredados: se borran en la oleada 3», los 14 nombres viejos apuntando a los nuevos (`red_primary` → `@color/bt_primary`, `gray_text_dark` → `@color/bt_on_surface`, `gray_text_muted` → `@color/bt_on_surface_variant`, `gray_border` → `@color/bt_outline`, `gray_background` → `@color/bt_background`, `red_light` → `@color/bt_primary_container`, `yellow_secondary` y `yellow_light` → `@color/bt_secondary_container`, `green_online` y `green_online_dark` → `@color/bt_success`, `red_offline` → `@color/bt_error`, `orange_pending` → `@color/bt_on_secondary_container`; `white` y `black` se quedan literales).
2. **Atributos propios** en `attrs.xml` (formato `color`): `colorSuccess`, `colorSuccessContainer`, `colorRating`, `colorCatalogHeader`, `colorOnCatalogHeader`, `textColorSecondaryStrong`.
3. **Tema** en `values/themes.xml`: `Base.Theme.Boticaria` hereda de `Theme.Material3.DayNight.NoActionBar` y `Theme.Boticaria` de él. Asigna todos los roles de Material (`colorPrimary`, `colorOnPrimary`, `colorPrimaryContainer`, `colorOnPrimaryContainer`, `colorSecondary` = primario, `colorOnSecondary`, `colorSecondaryContainer`, `colorOnSecondaryContainer`, `colorTertiary` = éxito, `colorError`, `colorOnError`, `android:colorBackground`, `colorOnBackground`, `colorSurface`, `colorOnSurface`, `colorSurfaceVariant`, `colorOnSurfaceVariant`, `colorOutline`, `colorOutlineVariant`, `colorSurfaceContainerLowest`…`Highest` (Lowest/Low/Container = superficie; High/Highest = `bt_surface_variant`), `android:textColorPrimary`, `android:textColorSecondary`), los 6 atributos propios, `android:windowBackground`, barras del sistema transparentes (`android:statusBarColor`, `android:navigationBarColor`) y los estilos por defecto de componentes del paso 5 (`materialButtonStyle`, `materialButtonOutlinedStyle`, `materialIconButtonFilledStyle`, `materialIconButtonFilledTonalStyle`, `materialCardViewStyle`, `chipStyle`, `textInputStyle`, `bottomNavigationStyle`) y las esquinas (`shapeAppearanceCornerSmall` 10 dp, `Medium` 12 dp, `Large` 16 dp, `ExtraLarge` 24 dp). Todo lo que cambia en oscuro cambia por `values-night/colors.xml`; por eso se borra `values-night/themes.xml`.
4. **Tamaños** en `dimens.xml`: espacios `space_xs` 4, `space_sm` 8, `space_md` 12, `space_lg` 16, `space_xl` 24, `space_xxl` 32 dp; `screen_margin` 16; radios `radius_card` 16, `radius_illustration` 12, `radius_button` 12, `radius_segment` 10, `radius_chip` 10, `radius_search` 24; `touch_target` 48; `button_height` 52; `search_height` 48; íconos `icon_sm` 16, `icon_md` 20, `icon_lg` 24; `add_button_size` 36; `step_circle` 28; `step_line` 2; `logo_large` 92; `logo_small` 36; `avatar_profile` 80; `avatar_driver` 48; `thumb_list` 56; `illustration_card` 112; `illustration_detail` 220; `card_elevation` 1 (0 en `values-night/dimens.xml`); `stroke_thin` 1; `stroke_outline_button` 1.5; `stroke_selected` 2; textos `text_brand` 32, `text_price_large` 26, `text_title` 22, `text_headline` 16, `text_price` 15, `text_button` 15, `text_body` 14, `text_caption` 12, `text_label` 11 sp.
5. **Estilos** en `styles.xml`:
   - Texto: `TextAppearance.Boticaria.Brand`, `.Title`, `.Headline`, `.Body`, `.BodyStrong` (como Body en negrita), `.Caption`, `.Label`, `.Price` (color `?attr/colorPrimary`), `.PriceLarge` y `.Button`, según la tabla «Tipografía» (fuente del sistema `sans-serif`, `android:letterSpacing` 0, colores `?attr/colorOnSurface` o `?attr/colorOnSurfaceVariant` en Caption).
   - Botones: `Widget.Boticaria.Button` (relleno, 52 dp, radio 12 dp, sin insets), `.Button.Outlined` (borde 1,5 dp `?attr/colorOutline`, texto `?attr/colorPrimary`), `.Button.Text`, `.Button.Segment` (para `MaterialButtonToggleGroup`: marcado = primario con texto `?attr/colorOnPrimary`; sin marcar = superficie con borde; radio 10 dp), `Widget.Boticaria.IconButton.Filled` (círculo primario) y `.IconButton.Tonal` (círculo `?attr/colorSurfaceVariant`, ícono `?attr/colorOnSurface`): área táctil de 48 dp con el círculo visible de 36 dp.
   - `Widget.Boticaria.Card` (elevada, `?attr/colorSurface`, radio 16, elevación `@dimen/card_elevation`) y `.Card.Checkable` (`android:checkable`, borde 2 dp primario solo cuando está marcada, sin ícono de check).
   - `Widget.Boticaria.Chip.Filter` (radio 10; marcado = `?attr/colorPrimaryContainer` con texto e ícono `?attr/colorOnPrimaryContainer`; sin marcar = superficie con borde `?attr/colorOutline`).
   - `Widget.Boticaria.TextInputLayout` (contorno, radio 12, borde primario al enfocar).
   - `Widget.Boticaria.SearchField` (para un `EditText`: fondo `@drawable/bg_search`, alto 48 dp, `drawableStart` `@drawable/ic_search` con `android:drawableTint`, padding 16 dp, texto Body, pista `?attr/colorOnSurfaceVariant`). El ícono lo dibuja BT-04 en paralelo; el nombre está en el contrato.
   - `Widget.Boticaria.BottomNavigation` (fondo superficie, etiquetas siempre visibles, indicador en píldora `?attr/colorPrimaryContainer`, íconos y textos con la lista de estados `color/nav_item`).
   - Insignias (`TextView`): `Widget.Boticaria.Badge` (Label, padding 8 × 3 dp) y `.Badge.Success`, `.Badge.Rx`, `.Badge.Warn`, `.Badge.Neutral` con su fondo y color de texto.
   - Usa `paddingStart/End/Top/Bottom`, nunca `paddingHorizontal` ni `paddingVertical` (no existen antes de la API 26).
6. **Listas de estados** en `res/color/`: `nav_item.xml`, `chip_background.xml`, `chip_stroke.xml`, `chip_text.xml`, `segment_background.xml`, `segment_text.xml`, `segment_stroke.xml`, `card_stroke_checkable.xml` y `text_input_stroke.xml`, con `?attr/…` y `android:state_checked` / `state_focused`.
7. **Fondos** `res/drawable/bg_*.xml` (`shape` con `?attr/…`): `bg_card`, `bg_search` (píldora, superficie), `bg_illustration` (`colorSurfaceVariant`, radio 12), `bg_badge_success`, `bg_badge_rx` (`colorPrimaryContainer`), `bg_badge_warn` (`colorSecondaryContainer`), `bg_badge_neutral`, `bg_notice_rx`, `bg_notice_cream`, `bg_upload_dashed` (borde punteado 1,5 dp `colorOutline`, guion 6 dp, espacio 4 dp, radio 12), `bg_circle_primary`, `bg_circle_tonal`, `bg_circle_cream`, `bg_step_done`, `bg_step_current` (aro 2 dp primario sobre superficie), `bg_step_pending`, `bg_bottom_bar` (superficie con línea superior de 1 dp `colorOutline`), `bg_catalog_header` (`colorCatalogHeader`). Reescribe los 5 viejos con los tokens nuevos (mismos nombres).
8. **Prueba** `ThemeTest` (Robolectric): con `ContextThemeWrapper(context, R.style.Theme_Boticaria)` resuelve `colorPrimary` = `#D32F3A`, `colorSuccess` = `#166B42` y `colorCatalogHeader` = `#D32F3A`; con `@Config(qualifiers = "night")`, `#FF6B70`, `#6FD39C` y `#3A1A1D`. Además, una prueba de contraste WCAG (luminancia relativa) que exige ≥ 4,5:1 en claro y en oscuro para: `on_primary`/`primary`, `primary`/`surface`, `on_primary_container`/`primary_container`, `on_secondary_container`/`secondary_container`, `on_surface_variant`/`background`, `on_surface_variant`/`surface_variant`, `success`/`success_container` y `on_catalog_header`/`catalog_header`, leyendo los colores de los recursos.

## Criterios de aceptación

- [ ] `grep -rn "FFD400\|E51A24\|Light.NoActionBar" app/src/main/res` no devuelve nada.
- [ ] `test ! -e app/src/main/res/values-night/themes.xml`.
- [ ] Los 14 nombres de color heredados y los 5 `bg_*` viejos siguen existiendo.
- [ ] Cada atributo y estilo padre usado existe en el `values.xml` de Material indicado arriba (el jefe lo compila).
- [ ] `grep -rn "paddingHorizontal\|paddingVertical\|layout_marginHorizontal\|layout_marginVertical" app/src/main/res/values app/src/main/res/drawable` no devuelve nada.
- [ ] `tool/verificar.sh chore/fase-0` sin fallas.

## Qué se probará en el celular (lo hace el humano)

Con la oleada 2 aplicada: la app se ve igual a las maquetas en tema claro y oscuro, y cambiar el tema del celular cambia la app.
