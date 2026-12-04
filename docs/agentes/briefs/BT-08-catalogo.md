# Brief BT-08 · Catálogo y detalle de producto

- **Rama:** `feat/bt-08-catalogo` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-08-catalogo`
- **Rama base:** la indicada por el jefe al lanzar · **Verificación:** `tool/verificar.sh <rama-base>`
- **Lee primero:** `AGENTS.md`, `docs/agentes/oleada-2.md`, «Catálogo» y «Detalle de producto» en `docs/diseno.md`, y esas maquetas en `docs/diseno/propuesta-1.png` (claro) y `propuesta-2.png` (catálogo oscuro).
- **Objetivo:** el catálogo se ve como la maqueta (cabecera roja con la dirección y el buscador, filtros, rejilla de tarjetas con ilustración) y cada producto abre una pantalla de detalle nueva desde la que se agrega la cantidad deseada.

## Contexto (por qué)

`ui/catalog/CatalogFragment.java` y `ProductAdapter.java` usan la fachada vieja, cargan imágenes por nombre a mano, tienen categorías y textos fijos en español y no existe pantalla de detalle. Categorías de la semilla: 8 medicamentos, 4 cuidado personal, 3 bebés y 2 bienestar (17 en total).

## Archivos permitidos

- `app/src/main/java/dev/yoner/boticaria/ui/catalog/CatalogFragment.java`
- `app/src/main/java/dev/yoner/boticaria/ui/catalog/CatalogViewModel.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/ui/catalog/ProductAdapter.java`
- `app/src/main/java/dev/yoner/boticaria/ui/catalog/ProductDetailFragment.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/ui/catalog/ProductDetailViewModel.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/ui/catalog/CategoryLabels.java` (**nuevo**: constante de categoría → `@StringRes`)
- `app/src/main/res/layout/fragment_catalog.xml`, `item_product.xml`
- `app/src/main/res/layout/fragment_product_detail.xml` (**nuevo**)
- `app/src/main/res/values/strings_catalog.xml`, `app/src/main/res/values-es/strings_catalog.xml` (**nuevos**)
- `app/src/test/java/dev/yoner/boticaria/ui/catalog/CatalogViewModelTest.java`, `ProductDetailViewModelTest.java` (**nuevos**)

## Qué hacer

1. **Cabecera** (`bg_catalog_header`, textos `?attr/colorOnCatalogHeader`):
   - «Entregar en» (Caption) y la dirección de la usuaria (`currentUser().getAddress()`, una línea con elipsis) con `ic_location` e `ic_expand_more`; tocarla lleva a Perfil (`showTab(R.id.navigation_profile)`);
   - `ic_logo` de 36 dp a la derecha (decorativo);
   - debajo, el buscador `EditText` con `Widget.Boticaria.SearchField`, pista «Buscar medicamentos o productos», acción `actionSearch` que oculta el teclado, y un botón `ic_close` para borrar que aparece solo con texto.
2. **Filtros:** `ChipGroup` de una línea en un `HorizontalScrollView`, `singleSelection` y `selectionRequired`, chips `Widget.Boticaria.Chip.Filter`: Todos, Medicamentos, Cuidado personal, Bebés, Bienestar (`Product.CATEGORY_*`).
3. **Rejilla:** `RecyclerView` de 2 columnas con `ProductAdapter` (`ListAdapter`). Tarjeta (`Widget.Boticaria.Card`), de arriba abajo:
   - ilustración sobre `bg_illustration` (alto `@dimen/illustration_card`) con la insignia `Widget.Boticaria.Badge.Rx` «Fórmula» si la requiere;
   - categoría (Caption);
   - nombre (BodyStrong, 2 líneas);
   - precio (`TextAppearance.Boticaria.Price`) y el botón «+» `Widget.Boticaria.IconButton.Filled` con `contentDescription` «Agregar %1$s al carrito».

   Tocar la tarjeta abre el detalle (`showProductDetail(id)`). Tocar «+» agrega 1 a `CartStore` y muestra un `Snackbar` «%1$s agregado al carrito» con la acción «Ver carrito» (`showTab(R.id.navigation_cart)`).
4. **Vacío:** si no hay resultados, `ic_search` grande, «No encontramos productos para «%1$s»» (o «No hay productos en esta categoría» sin búsqueda) y el botón «Borrar filtros» (Todos + búsqueda vacía).
5. **`CatalogViewModel`:**
   - `MediatorLiveData` que combina `repository.products()`, la categoría y la búsqueda; filtra por categoría y con `TextMatcher.matches(nombre + " " + principioActivo, consulta)` (el principio activo puede ser null);
   - categoría y búsqueda sobreviven a la rotación;
   - expone la dirección;
   - `addToCart(Product)` con un `Event` para el `Snackbar`.
6. **Detalle** (`ProductDetailFragment.newInstance(long)`, id en los argumentos):
   - fila superior con botón atrás `ic_arrow_back` (`contentDescription` «Volver»; llama a `requireActivity().getOnBackPressedDispatcher().onBackPressed()`) y la insignia «Venta libre» (Success) o «Requiere fórmula» (Rx);
   - ilustración grande en tarjeta (`@dimen/illustration_detail`);
   - categoría, nombre (Title), presentación, precio (`PriceLarge`) y descripción (`textColorSecondaryStrong`);
   - una tabla de dos columnas: Principio activo (si no es null), Presentación y Categoría;
   - si requiere fórmula, un aviso `bg_notice_rx` con `ic_file`: «Al pedir, adjunta tu fórmula médica desde Recetas.»;
   - barra fija abajo (`bg_bottom_bar`) con el selector de cantidad (`IconButton.Tonal` −/+, de 1 a 10, con `contentDescription`; la cantidad se anuncia con `accessibilityLiveRegion="polite"`) y el botón principal «Agregar · %1$s» con el total (precio × cantidad);
   - al agregar: `CartStore.add(product, cantidad)` y `Snackbar` con «Ver carrito»;
   - si el producto no existe, un texto de error y el botón volver.
7. **`ProductDetailViewModel`:** producto, cantidad (1–10), total, `add()` y evento del `Snackbar`. Recibe el id con un método `load(long id)` que solo tiene efecto la primera vez.
8. **Pruebas:**
   - `CatalogViewModelTest`:
     - sin filtros hay 17;
     - medicamentos 8, cuidado personal 4, bebés 3, bienestar 2;
     - «acetaminofen» → 1;
     - «crema» → 2;
     - bebés + «crema» → 1 (Crema antipañalitis);
     - búsqueda sin resultados → lista vacía;
     - la dirección es la de Ana;
     - `addToCart` suma 1 unidad y emite el evento.
   - `ProductDetailViewModelTest`: carga Amoxicilina (requiere fórmula); la cantidad no baja de 1 ni pasa de 10; el total con 3 unidades es 38.700; `add()` deja 3 unidades en el carrito.

## Criterios de aceptación

- [ ] `grep -rn "getIdentifier\|BoticariaViewModel\|\"Todos\"\|\"Medicamentos\"" app/src/main/java/dev/yoner/boticaria/ui/catalog` no devuelve nada.
- [ ] `ProductDetailFragment.newInstance(long)` existe con esa firma.
- [ ] El botón «+» y los botones −/+ tienen `contentDescription` y 48 dp de área táctil.
- [ ] `tool/verificar.sh <rama-base>` sin fallas.

## Qué se probará en el celular (lo hace el humano)

1. Buscar «acetaminofen» sin tilde.
2. Filtrar por Bebés.
3. Abrir Amoxicilina: aparece «Requiere fórmula»; agregar 2 desde el detalle.
4. El contador del carrito muestra 2.
5. Ver todo en tema oscuro.
