# Brief BT-04 · Ilustraciones, íconos y logo en vectores

- **Rama:** `feat/bt-04-ilustraciones` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-04-ilustraciones`
- **Rama base:** `chore/fase-0` · **Verificación:** `tool/verificar.sh chore/fase-0`
- **Lee primero:** `AGENTS.md`, la sección «Recursos» y la tabla «Catálogo» de `docs/arquitectura.md`, y la sección «Ícono» de `docs/diseno.md`.
- **Objetivo:** todas las imágenes de la app quedan como vectores propios (`VectorDrawable`), sin fotos ni marcas: 17 productos, 4 domiciliarios, 2 fórmulas de ejemplo, 31 íconos de interfaz, el logo y el ícono adaptativo, más el SVG de marca para la web y el README.

## Contexto (por qué)

La app usaba fotos PNG de productos con marcas reales (ya se borraron) y emojis como íconos. Las maquetas aprobadas ya traen el dibujo en SVG: ábrelas en `docs/diseno/maquetas.html` (en el `<script>`):

- `const ic = {…}`: íconos de 24 × 24 de trazo (`stroke-width 1.9`, puntas y uniones redondeadas, sin relleno).
- `function pkg(kind, cat)`: ilustración de empaque en lienzo 96 × 96 para `box`, `blister`, `bottle`, `tube`, `pack` y `effer`, coloreada con el color de su categoría.
- `function avatar(i)`: avatar ilustrado 48 × 48 (4 tonos de piel y 4 peinados).
- `const logoSvg`: cuadro de esquinas redondeadas con la cruz blanca.

Tu trabajo es **convertir** esos SVG a `VectorDrawable` de Android (y dibujar los pocos que faltan con el mismo estilo). Recuerda: `VectorDrawable` solo tiene `<path>`, `<group>` y `<clip-path>`; los `<rect>`, `<circle>`, `<ellipse>`, `<line>` y `<polyline>` se pasan a `pathData` (arcos `A`), `opacity` y `rgba()` se pasan a color `#AARRGGBB` o a `android:fillAlpha`, y `var(--c-…)` al color de la categoría.

Colores de categoría (solo dentro de las ilustraciones): medicines `#2B78B5`, personal_care `#8457BF`, baby `#D9732F`, wellness `#3C9449`. Rojo de marca `#D32F3A`; crema `#FFF1E6`.

## Archivos permitidos

- `app/src/main/res/drawable/img_prod_*.xml` (**17 nuevos**, nombres de la tabla «Catálogo»)
- `app/src/main/res/drawable/img_avatar_1.xml` … `img_avatar_4.xml` (**nuevos**)
- `app/src/main/res/drawable/img_rx_demo_1.xml`, `img_rx_demo_2.xml` (**nuevos**)
- `app/src/main/res/drawable/ic_logo.xml` (**nuevo**)
- `app/src/main/res/drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml` (se reescriben) e `ic_launcher_monochrome.xml` (**nuevo**)
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`
- Los 31 `app/src/main/res/drawable/ic_*.xml` de la lista de `docs/arquitectura.md` (**nuevos**)
- `docs/brand/boticaria-icon.svg`, `docs/brand/boticaria-logo.svg` (**nuevos**)
- `app/src/test/java/dev/yoner/boticaria/res/DrawablesTest.java` (**nuevo**)

No borres ni cambies los íconos viejos (`ic_baby`, `ic_cart`, `ic_catalog`, `ic_driver`, `ic_medicine`, `ic_orders`, `ic_personal_care`, `ic_prescription`, `ic_profile`, `app_logo`): los layouts actuales todavía los usan.

## Qué hacer

1. **Productos** (`img_prod_*`): `android:width/height="96dp"`, `viewportWidth/Height="96"`. Cada producto usa el tipo de empaque (columna «Ilustración») y el color de su categoría. Los productos que comparten empaque y categoría deben distinguirse en un detalle simple de la etiqueta o del empaque (franjas, una gota, una hoja, una pastilla, un sol en el protector solar, un biberón en la fórmula infantil, una gota de jarabe…), sin texto ni letras. Los dos que piden fórmula (`img_prod_amoxicilina`, `img_prod_losartan`) no llevan marca especial: la insignia «Fórmula» la pone la interfaz.
2. **Avatares** (`img_avatar_1..4`): 48 dp, viewport 48, iguales a `avatar(0..3)` de las maquetas: fondo crema `#FFF1E6`, camiseta `#D32F3A`, piel y cabello de los arreglos `skins` y `hair`.
3. **Fórmulas de ejemplo** (`img_rx_demo_1`, `img_rx_demo_2`): 120 × 160 dp, viewport 120 × 160. Una hoja blanca `#FFFFFF` con borde `#E3E6EA`, una franja superior con una cruz pequeña `#D32F3A`, renglones grises `#C9CDD4` de largos variados en lugar de texto, el símbolo «Rx» dibujado con trazos, una firma ondulada en tinta azul `#2B4C9A` y un sello circular tenue. Las dos versiones se diferencian en la distribución de renglones y la firma. **Sin texto, nombres ni números legibles.**
4. **Logo** `ic_logo`: 48 dp, viewport 100, igual a `logoSvg` con fondo `#D32F3A` y cruz `#FFFFFF`.
5. **Ícono adaptativo:** `ic_launcher_background` = rojo `#D32F3A` en todo el lienzo 108 × 108. `ic_launcher_foreground` = la cruz blanca de `logoSvg`, centrada y de 44 unidades de ancho en el viewport 108 (dentro de la zona segura de 66), con un `<group>` de escala y traslación en vez de recalcular el trazo. `ic_launcher_monochrome` = la misma cruz (el sistema la tiñe). `mipmap-anydpi-v26/ic_launcher.xml` e `ic_launcher_round.xml` usan esos tres (`<monochrome android:drawable="@drawable/ic_launcher_monochrome"/>`).
6. **SVG de marca:** `docs/brand/boticaria-icon.svg` de 1024 × 1024 a sangre (rojo `#D32F3A` en todo el cuadro, sin esquinas redondeadas: el sistema aplica la máscara) con la cruz centrada en la misma proporción que el primer plano (44/108 del ancho). `docs/brand/boticaria-logo.svg` = el logo de esquinas redondeadas de `logoSvg` (viewBox 0 0 100 100).
7. **Íconos de interfaz** (los 31 de `docs/arquitectura.md`): 24 dp, viewport 24, raíz con `android:tint="?attr/colorControlNormal"`, trazos `android:strokeColor="@android:color/white"`, `android:strokeWidth="1.9"`, `strokeLineCap` y `strokeLineJoin` `round`, sin relleno; `ic_star` va **relleno** (`fillColor` blanco, sin trazo). Correspondencia con `ic` de las maquetas: `ic_nav_catalog` = grid, `ic_nav_prescriptions` = rx, `ic_nav_cart` = bag, `ic_nav_orders` = box, `ic_nav_profile` = user, `ic_search` = search, `ic_location` = pin, `ic_add` = plus, `ic_remove` = minus, `ic_arrow_back` = back, `ic_chevron_right` = chev, `ic_expand_more` = down, `ic_camera`, `ic_image`, `ic_check`, `ic_shield`, `ic_phone`, `ic_star`, `ic_info`, `ic_coupon` = tag, `ic_cash`, `ic_clock`, `ic_motorcycle` = moto, `ic_logout`, `ic_dark_mode` = moon, `ic_file` = rx, `ic_bag` = bag. Dibuja nuevos, con el mismo trazo: `ic_card_terminal` (datáfono: cuerpo redondeado con pantalla y teclado de puntos), `ic_bicycle`, `ic_delete` (papelera) e `ic_close` (equis). Si `ic_arrow_back` debe voltearse en idiomas de derecha a izquierda, añade `android:autoMirrored="true"` (también en `ic_chevron_right`).
8. **Prueba** `DrawablesTest` (Robolectric): para cada nombre de este brief, `getIdentifier(nombre, "drawable", paquete) != 0` y `ContextCompat.getDrawable(context, id) != null` (así un `pathData` mal escrito hace fallar la prueba); los `ic_*` nuevos miden 24 dp de ancho y alto (`getIntrinsicWidth()` a densidad mdpi = 24).

## Criterios de aceptación

- [ ] `ls app/src/main/res/drawable/img_prod_*.xml | wc -l` da 17 y sus nombres son exactamente los de la tabla «Catálogo».
- [ ] Existen los 31 `ic_*` de la lista, `img_avatar_1..4`, `img_rx_demo_1..2`, `ic_logo`, `ic_launcher_monochrome` y los dos SVG de `docs/brand/`.
- [ ] `grep -L 'colorControlNormal' <los 31 ic_*.xml>` no devuelve nada.
- [ ] `grep -rln "<rect\|<circle\|<ellipse\|<line\|<polyline\|rgba\|var(--" app/src/main/res/drawable` no devuelve nada.
- [ ] Cada archivo es XML bien formado (`tool/verificar.sh chore/fase-0` sin fallas).

## Qué se probará en el celular (lo hace el humano)

El ícono de la app en el lanzador (incluido el ícono temático monocromo de Android 13+) y, con la oleada 2, las ilustraciones del catálogo, el carrito y los pedidos.
