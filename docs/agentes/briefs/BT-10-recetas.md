# Brief BT-10 · Recetas: foto o galería sin permisos

- **Rama:** `feat/bt-10-recetas` · **Worktree:** `~/Desktop/Projects/worktrees/boticaria-feat-bt-10-recetas`
- **Rama base:** la indicada por el jefe al lanzar · **Verificación:** `tool/verificar.sh <rama-base>`
- **Lee primero:** `AGENTS.md`, `docs/agentes/oleada-2.md`, «Recetas» en `docs/diseno.md` y la maqueta «Recetas médicas» de `docs/diseno/propuesta-2.png`.
- **Objetivo:** subir una fórmula médica con la cámara o desde la galería **sin pedir ningún permiso**, guardando una copia reducida y bien orientada solo en el celular, con consentimiento explícito y estados honestos (Disponible, Adjunta al pedido #N, Usada).

## Contexto (por qué)

`ui/prescription/PrescriptionFragment.java` (470 líneas):

- pide `READ_MEDIA_IMAGES`, usa `ACTION_OPEN_DOCUMENT` y guarda la URI del proveedor, que deja de funcionar al reiniciar;
- decodifica los bitmaps completos en el hilo principal y no respeta la orientación EXIF;
- marca las recetas como «Aprobada» sin que nadie las revise.

El manifiesto ya no tiene permisos (oleada 1); este brief le agrega solo el `FileProvider` de la cámara.

API disponibles (sin dependencias nuevas): `ActivityResultContracts.PickVisualMedia` (Photo Picker, con respaldo automático en Android viejo), `ActivityResultContracts.TakePicture`, `androidx.core.content.FileProvider` y `androidx.exifinterface.media.ExifInterface` (1.4.2).

## Archivos permitidos

- `app/src/main/java/dev/yoner/boticaria/ui/prescription/PrescriptionFragment.java`
- `app/src/main/java/dev/yoner/boticaria/ui/prescription/PrescriptionViewModel.java` (**nuevo**)
- `app/src/main/java/dev/yoner/boticaria/ui/prescription/PrescriptionAdapter.java`
- `app/src/main/java/dev/yoner/boticaria/ui/prescription/PrescriptionItem.java` (**nuevo**: receta + estado + número de pedido)
- `app/src/main/java/dev/yoner/boticaria/data/images/PrescriptionImages.java` (**nuevo**)
- `app/src/main/res/layout/fragment_prescription.xml`, `item_prescription.xml`, `dialog_prescription_consent.xml`, `dialog_prescription_detail.xml`
- `app/src/main/res/xml/file_paths.xml` (**nuevo**)
- `app/src/main/AndroidManifest.xml` (solo el `<provider>` y `<queries>`)
- `app/src/main/res/values/strings_prescriptions.xml`, `app/src/main/res/values-es/strings_prescriptions.xml` (**nuevos**)
- `app/src/test/java/dev/yoner/boticaria/ui/prescription/PrescriptionViewModelTest.java` (**nuevo**)
- `app/src/test/java/dev/yoner/boticaria/data/images/PrescriptionImagesTest.java` (**nuevo**)

## Qué hacer

1. **`PrescriptionImages`** (sin `android.permission` de ningún tipo):
   - `public PrescriptionImages(Context context)` (usa el contexto de la aplicación);
   - `public File newCameraFile()`: archivo vacío en `cacheDir/camara/`;
   - `public Uri cameraUri(File file)`: `FileProvider.getUriForFile(context, context.getPackageName() + ".archivos", file)`;
   - `public String importImage(Uri source) throws IOException`: lee con `ContentResolver`, decodifica con `inSampleSize` para no cargar más de lo necesario, rota según EXIF, reduce el lado mayor a 1600 px, guarda JPEG calidad 85 en `filesDir/recetas/<uuid>.jpg` y devuelve la ruta absoluta (nunca en el hilo principal);
   - `public Bitmap loadThumbnail(String path, int maxSidePx)`: miniatura respetando EXIF;
   - `public boolean delete(String path)`: solo borra dentro de `filesDir/recetas/`.
2. **Manifiesto:** `<provider android:name="androidx.core.content.FileProvider" android:authorities="${applicationId}.archivos" android:exported="false" android:grantUriPermissions="true">` con `@xml/file_paths` (`<cache-path name="camara" path="camara/"/>`), y `<queries>` con la intención `android.media.action.IMAGE_CAPTURE`. Nada más.
3. **Pantalla:**
   - «Recetas médicas» (Title) y la explicación «Sube la foto de tu fórmula. La necesitas para medicamentos con receta.»;
   - una tarjeta «Adjuntar fórmula médica» con una zona `bg_upload_dashed` (`ic_image`, «Toca para elegir una foto», «JPG o PNG · se guarda solo en este celular»; tocarla abre la galería) y dos botones: «Tomar foto» (`ic_camera`, relleno) y «Galería» (`ic_image`, `Button.Outlined`);
   - el aviso `bg_notice_cream` con `ic_shield`: «Antes de guardarla aceptas su uso para despachar tu pedido (Ley 1581 de 2012).»;
   - «Mis recetas» (Headline) y la lista.
4. **Flujo:** cámara (`TakePicture` con `cameraUri(newCameraFile())`; si no hay app de cámara, `Snackbar` «No hay una app de cámara disponible») o galería (`PickVisualMedia` solo imágenes).
   1. Se importa en segundo plano, con progreso visible.
   2. Se abre el diálogo de consentimiento (`dialog_prescription_consent.xml`): miniatura, «Título» obligatorio (ej.: «Medicina general»), «Notas» opcional y la casilla «Acepto el uso de esta fórmula para despachar mis pedidos (Ley 1581 de 2012)».
   3. «Guardar» se activa solo con título y casilla marcada.
   4. Guardar → `repository.addPrescription(...)` y `Snackbar` «Fórmula guardada».
   5. Cancelar → se borra la copia importada.
5. **Lista** (`PrescriptionAdapter`, `ListAdapter` de `PrescriptionItem`):
   - miniatura de 56 dp: las `drawable:` con `Images.drawableId`, las de archivo con `loadThumbnail` en un ejecutor de fondo y caché `LruCache`, comprobando que la vista no se reutilizó;
   - título, fecha (`Dates.shortDate`), insignia de estado («Disponible» Success, «Adjunta al pedido #%1$d» Rx, «Usada» Neutral) e `ic_chevron_right`.
6. **Detalle** (`dialog_prescription_detail.xml`): la imagen grande (decodificada fuera del hilo principal), título, fecha, estado y notas. «Eliminar» solo si está Disponible, con confirmación; al borrar se borra también el archivo (lo hace el repositorio).
7. **Vacío:** `ic_file` grande, «Aún no tienes fórmulas» y «Toma una foto o elige una imagen de tu galería».
8. **`PrescriptionViewModel`:**
   - combina `prescriptions()` y `orders()` en `List<PrescriptionItem>` con `PrescriptionState.of(orderId, etapa del pedido)` y el reloj del repositorio;
   - estados de importando y guardando;
   - importa con un ejecutor propio que se apaga en `onCleared`;
   - eventos de mensajes.
9. **Pruebas:**
   - `PrescriptionViewModelTest`:
     - con la semilla, «Control de tensión» está Disponible y «Medicina general» está Usada (pedido 1038 entregado);
     - un pedido nuevo con la receta 2 la deja Adjunta al pedido 1039;
     - borrar la receta 1 da `error_prescription_in_use`.
   - `PrescriptionImagesTest` (Robolectric con `@GraphicsMode(GraphicsMode.Mode.NATIVE)`):
     - un JPEG de 3000 × 2000 importado queda en `filesDir/recetas/` con lado mayor ≤ 1600;
     - uno con EXIF `ORIENTATION_ROTATE_90` sale vertical (alto > ancho);
     - `delete` no borra archivos fuera de `filesDir/recetas/`.

## Criterios de aceptación

- [ ] `grep -n "uses-permission" app/src/main/AndroidManifest.xml` no devuelve nada.
- [ ] `grep -rn "ACTION_OPEN_DOCUMENT\|READ_MEDIA\|requestPermissions\|Aprobada\|Approved" app/src/main` no devuelve nada.
- [ ] `grep -rn "BitmapFactory" app/src/main/java/dev/yoner/boticaria/ui` no devuelve nada (decodificar es de `PrescriptionImages`).
- [ ] `tool/verificar.sh <rama-base>` sin fallas.

## Qué se probará en el celular (lo hace el humano)

1. «Tomar foto»: la cámara abre sin pedir permisos.
2. Aceptar el consentimiento: la receta aparece Disponible y bien orientada.
3. «Galería» abre el selector de fotos de Android.
4. Cerrar y abrir la app: la imagen sigue ahí.
5. Borrar una receta disponible.
