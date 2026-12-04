# Diseño de Boticaria

Diseño aprobado el 2026-12-04: **el diseño original de la app, pulido**. Se
conservan el rojo como color de marca, las tarjetas blancas, los precios en
rojo, el botón «+» redondo, la cruz del logo, las 5 pestañas y el seguimiento
del pedido en 4 pasos.

Maquetas de referencia (abre el HTML en el navegador):

- `docs/diseno/maquetas.html`: todas las pantallas, claro y oscuro.
- `docs/diseno/hoy.png`: cómo se veía la app antes (reconstruida desde los layouts).
- `docs/diseno/propuesta-1.png`: ingreso, catálogo, detalle de producto y carrito.
- `docs/diseno/propuesta-2.png`: recetas, pedidos, perfil, catálogo y carrito en oscuro.

> En las maquetas la app se llama «Malva»: era un nombre provisional. El
> nombre definitivo es **Boticaria**.

## Reglas que no se negocian

1. **Ningún color, tamaño ni texto fijo en layouts o Java.** Colores con
   atributos del tema (`?attr/colorPrimary`, `?attr/colorOnSurfaceVariant`,
   `?attr/colorSuccess`…), tamaños con `@dimen/…`, textos con `@string/…`.
   `Color.parseColor` y `#RRGGBB` fuera de `res/values*/colors.xml` están prohibidos.
2. **Sin emojis como íconos** (💳 ⭐ 🏷️ 📎 🛵 ✅ ❌ ☁ 📱). Se usan los
   vectores de `res/drawable/ic_*.xml`.
3. **Áreas táctiles de 48 dp o más.** Si el ícono es más pequeño, se agranda
   el área con padding o `minWidth/minHeight`.
4. **Contraste mínimo 4,5:1** para texto normal en claro y en oscuro.
5. Los íconos que dan información llevan `contentDescription`; los decorativos
   junto a un texto, `android:importantForAccessibility="no"`.
6. Texto con mayúscula inicial solamente: «Mi carrito», «Realizar pedido» (no
   «Mi Carrito de Compras»).

## Color

Se cambió el rojo `#E51A24` por `#D32F3A` (contraste 4,96:1 sobre blanco) y el
amarillo `#FFD400` desaparece: rojo con amarillo es la identidad de una cadena
real de droguerías. En su lugar se usa un crema durazno.

| Rol (atributo del tema) | Claro | Oscuro | Uso |
| :--- | :--- | :--- | :--- |
| `colorPrimary` | `#D32F3A` | `#FF6B70` | Botones, precios, «+», cabecera del catálogo, pestaña activa |
| `colorOnPrimary` | `#FFFFFF` | `#2B0306` | Texto sobre el rojo |
| `colorPrimaryContainer` | `#FCE4E5` | `#3F1D20` | Chip seleccionado, insignia «Fórmula», aviso de receta |
| `colorOnPrimaryContainer` | `#A3202A` | `#FFB3B5` | Texto sobre lo anterior |
| `colorSecondaryContainer` (crema) | `#FFF1E6` | `#2E241C` | Fondo de avatares, avisos legales |
| `colorOnSecondaryContainer` | `#9A3412` | `#FFB27F` | Texto de avisos |
| `android:colorBackground` | `#F7F8FA` | `#121418` | Fondo de las pantallas |
| `colorSurface` | `#FFFFFF` | `#1C1F25` | Tarjetas, barra inferior, barras fijas |
| `colorSurfaceVariant` | `#F0F2F5` | `#262A31` | Buscador, fondo de ilustraciones, botones +/− |
| `colorOnSurface` | `#1C2026` | `#ECEEF2` | Texto principal |
| `colorOnSurfaceVariant` | `#5F6670` | `#A0A6B0` | Texto secundario |
| `textColorSecondaryStrong` (propio) | `#3D434D` | `#C9CDD4` | Descripciones largas |
| `colorOutline` | `#E3E6EA` | `#2C3038` | Bordes y divisores |
| `colorSuccess` (propio) | `#166B42` | `#6FD39C` | «Entregado», «Disponible», «Gratis», descuento |
| `colorSuccessContainer` (propio) | `#E3F4EA` | `#16302A` | Fondo de esas insignias |
| `colorRating` (propio) | `#E39A2B` | `#E39A2B` | Solo el ícono de estrella |
| `colorCatalogHeader` (propio) | `#D32F3A` | `#3A1A1D` | Cabecera del catálogo |
| `colorError` | `#B3261E` | `#F2B8B5` | Errores de formularios |

Colores de las ilustraciones por categoría (solo dentro de los vectores):
medicamentos `#2B78B5`, cuidado personal `#8457BF`, bebés `#D9732F`,
bienestar `#3C9449`. En oscuro las ilustraciones se ven sobre
`colorSurfaceVariant` y no cambian de color.

## Tipografía

La fuente del sistema, como la app original (Roboto en la mayoría de
celulares; MiSans en Xiaomi). Pesos: normal (400), medio (`sans-serif-medium`)
y negrita (700). Máximo 4 tamaños por pantalla.

| Estilo | Tamaño | Peso | Uso |
| :--- | :--- | :--- | :--- |
| `TextAppearance.Boticaria.Title` | 22 sp | negrita | Título de pantalla |
| `TextAppearance.Boticaria.Headline` | 16 sp | negrita | Título de sección o tarjeta |
| `TextAppearance.Boticaria.Body` | 14 sp | normal | Texto general |
| `TextAppearance.Boticaria.Caption` | 12 sp | normal | Texto secundario, categoría |
| `TextAppearance.Boticaria.Label` | 11 sp | negrita | Insignias, pestañas |
| `TextAppearance.Boticaria.Price` | 15 sp | negrita | Precio en listas (`colorPrimary`) |
| `TextAppearance.Boticaria.PriceLarge` | 26 sp | negrita | Precio en el detalle |

## Formas, espacios y elevación

- Rejilla de 4 y 8 dp. Margen de pantalla 16 dp; separación entre bloques 12 a 16 dp.
- Radios: tarjetas 16 dp; ilustraciones dentro de tarjetas 12 dp; botones 12 dp
  (los segmentados de pago y cupón 10 dp); chips 10 dp; buscador 24 dp;
  insignias en píldora; avatares y botón «+» circulares.
- Botón principal: 52 dp de alto, ancho completo, texto de 15 sp en negrita.
  Botón secundario: contorno de 1,5 dp (`colorOutline`) y texto `colorPrimary`.
- Tarjetas: sin borde, sombra muy suave (elevación 1 dp) en claro; sin sombra
  en oscuro (las separa el color de superficie).
- Barra inferior: `colorSurface` con divisor superior, 5 destinos con etiqueta
  (Catálogo, Recetas, Carrito, Pedidos, Perfil), indicador en píldora
  `colorPrimaryContainer` y contador del carrito en `colorPrimary`.

## Pantallas (resumen de las maquetas)

- **Barra de estado:** la app dibuja de borde a borde (`EdgeToEdge`). Detrás
  de la barra de estado va `colorPrimary` en claro y `android:colorBackground`
  en oscuro, con íconos claros en ambos casos. En el catálogo, la franja se
  une con su cabecera roja.
- **Ingreso:** logo de 92 dp, «Boticaria» en `colorPrimary` 32 sp, frase
  «Tu droguería de barrio, en el celular», tarjeta con correo y contraseña,
  botón «Iniciar sesión», botón secundario «Entrar con la cuenta demo», enlace
  «¿No tienes cuenta? Regístrate» y el aviso «App de demostración: los pedidos
  no se envían a ninguna droguería real».
- **Catálogo:** cabecera `colorCatalogHeader` con «Entregar en» + dirección y
  el logo pequeño; buscador blanco dentro de la cabecera; chips de categoría;
  rejilla de 2 columnas con tarjetas (ilustración sobre `colorSurfaceVariant`,
  insignia «Fórmula», categoría, nombre en 2 líneas, precio rojo y «+»
  circular de 36 dp). Tocar la tarjeta abre el detalle.
- **Detalle de producto (nueva):** botón atrás, insignia «Venta libre» o «Requiere
  fórmula», ilustración grande en tarjeta, categoría, nombre, presentación,
  precio grande, descripción, tabla (principio activo, presentación, unidades)
  y barra inferior fija con selector de cantidad y «Agregar · $ total».
- **Carrito:** «Mi carrito», productos con selector −/+ circular, aviso de
  fórmula en `colorPrimaryContainer`, «Elige tu domiciliario» con tarjetas
  horizontales (avatar ilustrado, nombre, estrella + calificación, vehículo;
  la elegida con borde rojo de 2 dp), método de pago «Efectivo» / «Datáfono»
  (se paga al recibir; **nunca** se piden datos de tarjeta), cupón, resumen y
  barra fija con «Total a pagar» y «Realizar pedido».
- **Recetas:** título y explicación, tarjeta «Adjuntar fórmula médica» con
  zona punteada, «Tomar foto» y «Galería», aviso de la Ley 1581 de 2012 en
  crema, y lista «Mis recetas» con estado (Disponible, Adjunta al pedido #N, Usada).
- **Pedidos:** «Seguimiento de pedidos», tarjeta del pedido activo con tiempo
  estimado, 4 pasos (círculos de 28 dp: hecho = rojo con ✓, actual = aro rojo,
  pendiente = gris con número), domiciliario con botón de llamada, e historial.
- **Perfil:** círculo rojo con la inicial, nombre y correo, tarjeta con
  campos, «Guardar cambios», ajustes (Tema: automático/claro/oscuro; Acerca de)
  y «Cerrar sesión».

## Ícono

Cuadro rojo `#D32F3A` con esquinas de 24/100 y cruz blanca de puntas
redondeadas. Fuente: `docs/brand/boticaria-icon.svg`. Ícono adaptativo con
fondo rojo, la cruz como primer plano y versión monocromática (Android 13+).
