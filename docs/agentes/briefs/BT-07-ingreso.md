# Brief BT-07 · Ingreso y registro con cuenta demo

- **Rama:** `feat/bt-07-ingreso` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-07-ingreso`
- **Rama base:** la indicada por el jefe al lanzar · **Verificación:** `tool/verificar.sh <rama-base>`
- **Lee primero:** `AGENTS.md`, `docs/agentes/oleada-2.md`, «Ingreso» en `docs/diseno.md` y la maqueta «Ingreso» de `docs/diseno/propuesta-1.png`.
- **Objetivo:** quien abre la app por primera vez entiende qué es y entra en un toque con la cuenta demo, o crea su cuenta; los errores se muestran en el campo que corresponde.

## Contexto (por qué)

`ui/auth/AuthActivity.java` usa la fachada vieja, valida a mano con `Toast`, tiene textos y colores fijos y no maneja el teclado ni los insets de Android 15+. El repositorio ya ofrece `login`, `loginDemo` y `register` con errores en `R.string.error_*`.

## Archivos permitidos

- `app/src/main/java/dev/yoner/boticaria/ui/auth/AuthActivity.java`
- `app/src/main/java/dev/yoner/boticaria/ui/auth/AuthViewModel.java` (**nuevo**)
- `app/src/main/res/layout/activity_auth.xml`
- `app/src/main/res/values/strings_auth.xml`, `app/src/main/res/values-es/strings_auth.xml` (**nuevos**)
- `app/src/test/java/dev/yoner/boticaria/ui/auth/AuthViewModelTest.java` (**nuevo**)

## Qué hacer

1. **Diseño** (de arriba abajo, en un `NestedScrollView` centrado):
   - `ic_logo` de 92 dp y «Boticaria» en `TextAppearance.Boticaria.Brand` color `?attr/colorPrimary`;
   - la frase «Your neighborhood drugstore, on your phone» / «Tu droguería de barrio, en el celular»;
   - una tarjeta con los campos;
   - el botón principal;
   - el botón secundario `Widget.Boticaria.Button.Outlined` «Entrar con la cuenta demo» (solo en modo ingreso);
   - el enlace para cambiar de modo;
   - abajo, el aviso con `bg_notice_cream` e `ic_info`: «App de demostración: los pedidos no se envían a ninguna droguería real.»
2. **Dos modos en la misma pantalla** (el modo vive en el ViewModel y sobrevive a la rotación):
   - Ingreso: correo y contraseña; botones «Iniciar sesión» y la cuenta demo; enlace «¿No tienes cuenta? Regístrate».
   - Registro: nombre, correo, teléfono, dirección y contraseña (ayuda «Mínimo 8 caracteres»); botón «Crear cuenta»; enlace «¿Ya tienes cuenta? Inicia sesión».

   Al cambiar de modo se conserva el correo.
3. **Campos** `TextInputLayout` del tema:
   - correo `textEmailAddress`, contraseña `textPassword` con `app:endIconMode="password_toggle"`, teléfono `phone`, dirección `textPostalAddress`, nombre `textPersonName`;
   - `android:autofillHints` (`emailAddress`, `password` o `newPassword`, `name`, `phone`, `postalAddress`);
   - acción del teclado «siguiente» y, en el último campo, «hecho», que envía el formulario.
4. **ViewModel** `AuthViewModel` (constructores del común):
   - estado de modo, cargando (botones desactivados y un `CircularProgressIndicator` en el botón o junto a él) y errores por campo (`LiveData` con `@StringRes` o 0);
   - evento `Event<Boolean>` de «entrar».

   Asignación de errores del repositorio:
   - `error_invalid_email` y `error_email_taken` → correo;
   - `error_weak_password` y `error_invalid_credentials` → contraseña;
   - `error_required_fields` → el primer campo vacío;
   - cualquier otro → `Snackbar` sobre la raíz.

   Al escribir en un campo se borra su error.
5. **AuthActivity:**
   - `EdgeToEdge.enable`; padding de barras del sistema y teclado en la raíz con `ViewCompat.setOnApplyWindowInsetsListener`;
   - íconos de la barra de estado oscuros en tema claro;
   - si ya hay sesión al abrir, va directo a `MainActivity`;
   - al entrar: `startActivity(MainActivity)` y `finish()`.
6. **Pruebas** `AuthViewModelTest`:
   - la cuenta demo emite «entrar»;
   - una clave errada deja `error_invalid_credentials` en el campo contraseña y cargando en false;
   - registrarse con un correo existente marca el correo;
   - la clave de 7 caracteres marca la contraseña;
   - un registro válido emite «entrar»;
   - el modo se conserva y al cambiarlo no se pierde el correo.

## Criterios de aceptación

- [ ] `grep -rn "Toast\|BoticariaViewModel\|Color\." app/src/main/java/dev/yoner/boticaria/ui/auth` no devuelve nada.
- [ ] `grep -c "autofillHints" app/src/main/res/layout/activity_auth.xml` da 5 o más.
- [ ] El aviso de demostración y el botón de la cuenta demo existen con textos en `strings_auth.xml` (inglés y español).
- [ ] `tool/verificar.sh <rama-base>` sin fallas.

## Qué se probará en el celular (lo hace el humano)

1. Instalación limpia → «Entrar con la cuenta demo» abre el catálogo.
2. Cerrar sesión, intentar con una clave errada: error bajo la contraseña.
3. Registrar una cuenta nueva y entrar.
4. Girar el celular en el registro: no se pierden los datos.
5. Con el teclado abierto se puede llegar al botón.
