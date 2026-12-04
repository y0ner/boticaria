# Brief BT-09 · Carrito y pedido

- **Rama:** `feat/bt-09-carrito` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-09-carrito`
- **Rama base:** la indicada por el jefe al lanzar · **Verificación:** `tool/verificar.sh <rama-base>`
- **Lee primero:** `AGENTS.md`, `docs/agentes/oleada-2.md`, «Carrito» en `docs/diseno.md` y las maquetas de carrito en `docs/diseno/propuesta-1.png` y `propuesta-2.png`.
- **Objetivo:** del carrito sale un pedido completo y honesto: cantidades, fórmula cuando hace falta, domiciliario, pago al recibir (efectivo o datáfono, **sin datos de tarjeta**), cupón, dirección y un resumen que siempre cuadra con `CartCalculator`.

## Contexto (por qué)

`ui/cart/CartFragment.java` (400 líneas) usa la fachada vieja, pide número de tarjeta, CVV y vencimiento, calcula con `double`, usa emojis (💳 ⭐ 🏷️ 📎) y un diálogo de domiciliario con datos ficticios fijos. El repositorio ya valida y guarda el pedido con `placeOrder(OrderRequest, Callback<Order>)`.

## Archivos permitidos

- `app/src/main/java/dev/yoner/boticaria/ui/cart/CartFragment.java`
- `app/src/main/java/dev/yoner/boticaria/ui/cart/CartViewModel.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/ui/cart/CartLineAdapter.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/ui/cart/CartItemAdapter.java` (**se borra**)
- `app/src/main/java/dev/yoner/boticaria/ui/cart/DriverAdapter.java`
- `app/src/main/res/layout/fragment_cart.xml`, `item_cart.xml`, `item_driver.xml`
- `app/src/main/res/layout/dialog_driver_detail.xml` (**se borra**)
- `app/src/main/res/values/strings_cart.xml`, `app/src/main/res/values-es/strings_cart.xml` (**nuevos**)
- `app/src/test/java/dev/yoner/boticaria/ui/cart/CartViewModelTest.java` (**nuevo**)

## Qué hacer

1. **Lista:** título «Mi carrito» (Title) con «%1$d productos» (`plurals`). Cada línea (`item_cart.xml`, tarjeta):
   - miniatura en `bg_illustration` (`@dimen/thumb_list`);
   - nombre, precio unitario (Caption) y total de la línea (Price);
   - selector `IconButton.Tonal` −/+ con la cantidad en medio; `contentDescription` «Quitar uno de %1$s» / «Agregar uno de %1$s»; en 1, el − pasa a `ic_delete` y quita la línea.
2. **Fórmula:** si `summary.requiresPrescription()`, una tarjeta `bg_notice_rx` con `ic_file`: «Tu pedido necesita fórmula médica».
   - Si hay recetas disponibles (`PrescriptionState.AVAILABLE`), un menú desplegable (`TextInputLayout` con estilo `ExposedDropdownMenu` del tema de Material y `MaterialAutoCompleteTextView`) con «%1$s · %2$s» (título · fecha); la primera queda elegida.
   - Si no hay, el texto «No tienes fórmulas disponibles» y el botón «Subir fórmula» (`showTab(R.id.navigation_prescriptions)`).
3. **Domiciliario:** «Elige tu domiciliario» (Headline) y una lista horizontal de tarjetas `Widget.Boticaria.Card.Checkable`: avatar (`img_avatar_*` en `bg_circle_cream`), nombre, `ic_star` con `?attr/colorRating` y la calificación con un decimal en el formato del idioma, y vehículo («Moto» / «Bicicleta» desde la constante). El mejor calificado queda elegido por defecto. `contentDescription` de cada tarjeta con nombre, calificación y vehículo; la elegida se anuncia como seleccionada.
4. **Pago:** «Método de pago» con un `MaterialButtonToggleGroup` (`singleSelection`, `selectionRequired`, botones `Widget.Boticaria.Button.Segment`) «Efectivo» (`ic_cash`) y «Datáfono» (`ic_card_terminal`), y la nota «Pagas al recibir. Nunca te pedimos datos de tarjeta.» Efectivo por defecto.
5. **Cupón:** `TextInputLayout` «Código» en mayúsculas (`textCapCharacters`) y botón «Aplicar».
   - Válido (`Coupons.isValid`): el texto de ayuda «Descuento del %1$d %% aplicado» en `?attr/colorSuccess` y el botón cambia a «Quitar».
   - Inválido: error «Este cupón no existe».

   El cupón se guarda normalizado.
6. **Dirección:** `TextInputLayout` «Dirección de entrega» con la dirección del perfil precargada (la primera vez).
7. **Resumen** (tarjeta):
   - Subtotal;
   - Domicilio: «Gratis» en `Widget.Boticaria.Badge.Success` o el valor, con la ayuda «Envío gratis desde 3 productos» si hay 1 o 2 unidades;
   - Descuento (código), en negativo y color de éxito, solo si hay.
8. **Barra fija** (`bg_bottom_bar`) siempre visible con «Total a pagar», el total (`TextAppearance.Boticaria.Price` grande) y el botón «Realizar pedido». Mientras se envía, el botón queda desactivado y aparece un indicador de progreso.
   - Si sale bien: se vacía el carrito, se limpia el cupón, se muestra un `Snackbar` sobre `requireActivity().findViewById(R.id.fragmentContainer)` «Pedido #%1$d recibido» y se va a Pedidos (`showTab(R.id.navigation_orders)`).
   - Si falla: `Snackbar` con el texto del error del repositorio.
9. **Vacío:** si no hay líneas, solo el estado vacío: `ic_nav_cart` grande, «Tu carrito está vacío», «Agrega productos desde el catálogo» y el botón «Ver catálogo» (`showTab(R.id.navigation_catalog)`).
10. **`CartViewModel`** (alcance de la actividad, ver contrato):
    - combina `cart.lines()`, el cupón y los domiciliarios, y el resumen con `CartCalculator.summarize`;
    - combina `prescriptions()` con `orders()` para saber cuáles están disponibles;
    - guarda domiciliario, pago, receta elegida, cupón y dirección;
    - `placeOrder()` arma el `OrderRequest` (receta solo si hace falta);
    - eventos de éxito (id del pedido) y de error (`@StringRes`).
11. **Pruebas** `CartViewModelTest`:
    - el resumen cambia al agregar líneas y con `SALUD20`;
    - un cupón inválido deja el error y no descuenta;
    - el domiciliario por defecto es Andrés P. (4,9);
    - con Amoxicilina en el carrito se pide fórmula y la disponible es solo la receta 2;
    - pedir con efectivo emite el éxito con el id 1039 y deja el carrito vacío;
    - pedir Amoxicilina sin receta elegida emite `error_prescription_required`.

## Criterios de aceptación

- [ ] `grep -rni "cvv\|tarjeta.*n[uú]mero\|card number\|expir" app/src/main/java/dev/yoner/boticaria/ui/cart app/src/main/res/layout/fragment_cart.xml` no devuelve nada.
- [ ] `test ! -e app/src/main/java/dev/yoner/boticaria/ui/cart/CartItemAdapter.java && test ! -e app/src/main/res/layout/dialog_driver_detail.xml`.
- [ ] Ningún cálculo de dinero fuera de `CartCalculator` (`grep -rn "\* 0\.\|/ 100" app/src/main/java/dev/yoner/boticaria/ui/cart` no devuelve nada).
- [ ] `tool/verificar.sh <rama-base>` sin fallas.

## Qué se probará en el celular (lo hace el humano)

1. Agregar Acetaminofén: domicilio $ 5.000.
2. Agregar 2 más: «Gratis».
3. Aplicar `salud20`.
4. Agregar Amoxicilina: aparece la fórmula «Control de tensión».
5. Elegir Valentina y Datáfono, y realizar el pedido: lleva a Pedidos con el número nuevo.
