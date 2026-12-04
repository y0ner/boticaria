# Brief BT-11 · Seguimiento de pedidos

- **Rama:** `feat/bt-11-pedidos` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-11-pedidos`
- **Rama base:** la indicada por el jefe al lanzar · **Verificación:** `tool/verificar.sh <rama-base>`
- **Lee primero:** `AGENTS.md`, `docs/agentes/oleada-2.md`, «Pedidos» en `docs/diseno.md` y la maqueta «Seguimiento de pedidos» de `docs/diseno/propuesta-2.png`.
- **Objetivo:** el pedido en curso se sigue en vivo (Recibido → Preparado → En camino → Entregado, simulado con el tiempo) con su domiciliario y un botón de llamada, y el historial muestra el detalle de cada pedido.

## Contexto (por qué)

`ui/orders/OrdersFragment.java` (350 líneas) leía el estado que escribía Firebase, mostraba la insignia «Sincronizado», tenía colores y textos fijos y un diálogo de detalle con emojis. Ahora la etapa sale de `OrderStatusSimulator.stageAt(createdAt, ahora)`: 0–2 min Recibido, 2–5 Preparado, 5–15 En camino y desde 15 Entregado.

## Archivos permitidos

- `app/src/main/java/dev/yoner/boticaria/ui/orders/OrdersFragment.java`
- `app/src/main/java/dev/yoner/boticaria/ui/orders/OrdersViewModel.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/ui/orders/OrderAdapter.java`
- `app/src/main/java/dev/yoner/boticaria/ui/orders/StageLabels.java` (**nuevo**: etapa → `@StringRes`)
- `app/src/main/res/layout/fragment_orders.xml`, `item_order.xml`, `dialog_order_detail.xml`
- `app/src/main/res/layout/view_order_steps.xml` (**nuevo**, se incluye en la tarjeta activa)
- `app/src/main/res/values/strings_orders.xml`, `app/src/main/res/values-es/strings_orders.xml` (**nuevos**)
- `app/src/test/java/dev/yoner/boticaria/ui/orders/OrdersViewModelTest.java` (**nuevo**)

## Qué hacer

1. **Pedido activo** (el más reciente que no está entregado), en una tarjeta:
   - «Pedido #%1$d» (Headline) con la insignia de la etapa (Rx para Recibido, Preparado y En camino);
   - `ic_clock` y «Llega en unos %1$d minutos» (`plurals`);
   - los 4 pasos de `view_order_steps.xml`: círculos de `@dimen/step_circle` unidos por líneas de `@dimen/step_line`:
     - hecho = `bg_step_done` con `ic_check` en `?attr/colorOnPrimary`;
     - actual = `bg_step_current` con el número en `?attr/colorPrimary`;
     - pendiente = `bg_step_pending` con el número en `?attr/colorOnSurfaceVariant`;
     - las líneas hechas en `?attr/colorPrimary` y las pendientes en `?attr/colorOutline`;
     - etiquetas debajo (la actual en negrita);
     - todo el bloque con un `contentDescription` del tipo «Paso 3 de 4: En camino».
   - La fila del domiciliario sobre `?attr/colorSurfaceVariant` (radio 12): avatar, «Tu domiciliario» (Caption), «%1$s · %2$s» (nombre · vehículo) y un `IconButton.Filled` con `ic_phone` (`contentDescription` «Llamar a %1$s») que abre `Intent.ACTION_DIAL` con `tel:` y el número sin espacios. Sin permiso `CALL_PHONE`.
2. **Historial** (Headline «Historial»): los demás pedidos, del más reciente al más viejo. Cada fila es una tarjeta con:
   - `ic_bag` sobre `bg_illustration`;
   - «Pedido #%1$d» y la fecha (`Dates.shortDate`);
   - el total (Price) y la insignia de su etapa («Entregado» en Success).

   Tocar la fila abre el detalle. Tocar la tarjeta activa también.
3. **Detalle** (`dialog_order_detail.xml` en un `MaterialAlertDialogBuilder` con vista propia y desplazable):
   - las líneas («%1$d × %2$s» y su total);
   - subtotal, descuento con el cupón, domicilio y total;
   - método de pago («Efectivo al recibir» / «Datáfono al recibir»);
   - dirección, domiciliario y, si tiene, la fórmula adjunta (título).
4. **Vivo:** el ViewModel guarda un `MutableLiveData<Long>` con «ahora». Un `Handler` del hilo principal lo actualiza cuando cambia la etapa del pedido activo (`millisToNextStage`) y cada 30 s mientras haya un pedido activo (para los minutos). Solo corre mientras el fragmento está visible (`onStart` / `onStop` llaman `startTicking()` / `stopTicking()`), y se quita en `onCleared`.
5. **Vacío:** `ic_nav_orders` grande, «Aún no tienes pedidos» y el botón «Ver catálogo» (`showTab(R.id.navigation_catalog)`).
6. **`OrdersViewModel`:** además de los constructores del común, uno de 4 argumentos `(Application, BoticariaRepository, CartStore, LongSupplier clock)` para las pruebas. Expone:
   - el pedido activo (o null) con su etapa, minutos y domiciliario;
   - el historial;
   - las líneas y la receta de un pedido para el detalle.
7. **Pruebas** `OrdersViewModelTest`:
   - con la semilla no hay activo y el historial es 1038, 1031 y 1027 en ese orden, todos Entregados;
   - tras un pedido nuevo en NOW, el activo es 1039, Recibido, con 15 minutos y el domiciliario elegido;
   - con el reloj en NOW + 6 min, la etapa es En camino y faltan 9 minutos;
   - con NOW + 16 min, ya no hay activo y el 1039 está primero en el historial.

## Criterios de aceptación

- [ ] `grep -rni "sincroniz\|synced\|isSynced" app/src/main/java/dev/yoner/boticaria/ui/orders app/src/main/res/layout` no devuelve nada.
- [ ] `grep -rn "CALL_PHONE\|ACTION_CALL\b" app/src/main` no devuelve nada (solo `ACTION_DIAL`).
- [ ] Los pasos tienen `contentDescription` con el paso actual.
- [ ] `tool/verificar.sh <rama-base>` sin fallas.

## Qué se probará en el celular (lo hace el humano)

1. Hacer un pedido: aparece en Recibido; a los 2 min pasa a Preparado y a los 5 a En camino sin tocar nada.
2. El botón de llamada abre el marcador con el número.
3. Abrir el detalle de un pedido del historial.
