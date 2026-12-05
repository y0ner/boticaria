# Brief BT-12 · Perfil, tema y acerca de

- **Rama:** `feat/bt-12-perfil` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-12-perfil`
- **Rama base:** la indicada por el jefe al lanzar · **Verificación:** `tool/verificar.sh <rama-base>`
- **Lee primero:** `AGENTS.md`, `docs/agentes/oleada-2.md`, «Perfil» en `docs/diseno.md` y la maqueta «Perfil» de `docs/diseno/propuesta-2.png`.
- **Objetivo:** la usuaria edita sus datos, elige el tema (automático, claro u oscuro), lee qué es la app y cierra sesión con confirmación.

## Contexto (por qué)

`ui/profile/ProfileFragment.java` usa la fachada vieja, guarda en la nube, tiene un interruptor de «modo sin conexión» que ya no tiene sentido, y textos y colores fijos. `ThemePrefs` (`BoticariaApp.from(app).themePrefs()`) ya guarda y aplica el tema.

## Archivos permitidos

- `app/src/main/java/dev/yoner/boticaria/ui/profile/ProfileFragment.java`
- `app/src/main/java/dev/yoner/boticaria/ui/profile/ProfileViewModel.java` (**nuevo**)
- `app/src/main/res/layout/fragment_profile.xml`
- `app/src/main/res/values/strings_profile.xml`, `app/src/main/res/values-es/strings_profile.xml` (**nuevos**)
- `app/src/test/java/dev/yoner/boticaria/ui/profile/ProfileViewModelTest.java` (**nuevo**)

## Qué hacer

1. **Cabecera:** un círculo `bg_circle_primary` de `@dimen/avatar_profile` con la inicial del nombre (Title, `?attr/colorOnPrimary`), el nombre (Headline) y el correo (Caption). El círculo es decorativo; el nombre y el correo se leen juntos.
2. **«Información del perfil»** (tarjeta):
   - `TextInputLayout` para nombre, teléfono (`phone`) y dirección de envío (`textPostalAddress`, varias líneas);
   - el botón «Guardar cambios», activo solo si algo cambió y nada quedó vacío;
   - al guardar, `repository.updateProfile(...)`, `Snackbar` «Cambios guardados» y los errores en su campo (`error_required_fields` en el campo vacío).
3. **Ajustes** (tarjeta con dos filas de 56 dp, `?attr/selectableItemBackground`):
   - «Tema» (`ic_dark_mode`) con el valor actual a la derecha («Automático», «Claro» u «Oscuro») e `ic_chevron_right`. Abre un `MaterialAlertDialogBuilder` de opción única con los tres valores; elegir llama `ThemePrefs.setMode` (Android recrea la actividad solo).
   - «Acerca de Boticaria» (`ic_info`) con «v%1$s» (`BuildConfig.VERSION_NAME`). Abre un diálogo con este texto: «Boticaria es una app de demostración de una droguería a domicilio. Los pedidos no se envían a ninguna droguería real y el estado avanza solo con el tiempo. Tus datos se guardan únicamente en este celular.» y «Código abierto con licencia MIT.». Tiene el botón «Ver el código» (`Intent.ACTION_VIEW` a `https://github.com/y0ner/boticaria`, con `try` / `catch` de `ActivityNotFoundException` → `Snackbar`) y «Cerrar».
4. **«Cerrar sesión»** (botón de texto con `ic_logout` en `?attr/colorPrimary`) → confirmación. Al aceptar: `repository.logout()`, `cart.clear()` y abrir `AuthActivity` con `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`.
5. **`ProfileViewModel`:** además de los constructores del común, uno de prueba `(Application, BoticariaRepository, CartStore, ThemePrefs)`. Expone:
   - usuaria actual;
   - borrador editable (sobrevive a la rotación), «hay cambios» y guardando;
   - errores por campo;
   - modo de tema;
   - eventos de mensajes y de «sesión cerrada».
6. **Pruebas** `ProfileViewModelTest`:
   - carga a Ana;
   - sin cambios no se puede guardar;
   - con el nombre vacío marca `error_required_fields`;
   - guardar un teléfono nuevo lo deja en la base y el correo sigue igual;
   - `setThemeMode(MODE_DARK)` lo guarda;
   - cerrar sesión deja `hasSession()` en false y el carrito vacío.

## Criterios de aceptación

- [ ] `grep -rni "offline\|sin conexión\|nube\|cloud\|firestore" app/src/main/java/dev/yoner/boticaria/ui/profile app/src/main/res/layout/fragment_profile.xml` no devuelve nada.
- [ ] El diálogo de tema ofrece exactamente Automático, Claro y Oscuro, y el valor elegido se ve en la fila.
- [ ] `tool/verificar.sh <rama-base>` sin fallas.

## Qué se probará en el celular (lo hace el humano)

1. Cambiar el teléfono y guardar; cerrar y abrir la app: sigue cambiado.
2. Tema Oscuro: toda la app cambia; volver a Automático.
3. «Acerca de» abre el diálogo.
4. Cerrar sesión vuelve al ingreso y el botón atrás no regresa a la app.
