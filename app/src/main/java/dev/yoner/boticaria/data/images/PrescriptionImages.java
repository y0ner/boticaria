package dev.yoner.boticaria.data.images;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.UUID;

/** Gestiona la captura, importación segura, rotación EXIF, miniaturas y borrado de recetas locales. */
public final class PrescriptionImages {

    private static final String CAMERA_DIR = "camara";
    private static final String RECIPES_DIR = "recetas";
    private static final String AUTHORITY_SUFFIX = ".archivos";
    private static final int MAX_IMAGE_SIDE_PX = 1600;
    private static final int JPEG_QUALITY = 85;

    private final Context appContext;

    /** Crea el gestor usando siempre el contexto de aplicación. */
    public PrescriptionImages(@NonNull Context context) {
        Objects.requireNonNull(context, "context requerido");
        this.appContext = context.getApplicationContext();
    }

    /** Crea un archivo temporal vacío en {@code cacheDir/camara/} para capturar una foto. */
    @NonNull
    public File newCameraFile() {
        File dir = new File(appContext.getCacheDir(), CAMERA_DIR);
        if (!dir.exists() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IllegalStateException("No se pudo crear el directorio temporal de cámara");
        }
        File file = new File(dir, "cam_" + UUID.randomUUID() + ".jpg");
        try {
            if (!file.exists() && !file.createNewFile()) {
                throw new IllegalStateException("No se pudo crear el archivo temporal de cámara");
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear el archivo temporal de cámara", e);
        }
        return file;
    }

    /** Construye el URI compartible por {@link FileProvider} para el archivo de cámara dado. */
    @NonNull
    public Uri cameraUri(@NonNull File file) {
        Objects.requireNonNull(file, "file requerido");
        return FileProvider.getUriForFile(
                appContext,
                appContext.getPackageName() + AUTHORITY_SUFFIX,
                file
        );
    }

    /**
     * Importa una imagen desde {@code source}, la muestrea para evitar uso excesivo de memoria,
     * corrige su orientación EXIF, limita su lado mayor a 1600 px y la guarda como JPEG en
     * {@code filesDir/recetas/<uuid>.jpg}. Nunca debe ejecutarse en el hilo principal.
     */
    @NonNull
    public String importImage(@NonNull Uri source) throws IOException {
        Objects.requireNonNull(source, "source requerido");

        int orientation = readExifOrientation(source);
        BitmapFactory.Options bounds = readBounds(source);

        BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
        decodeOptions.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_SIDE_PX);

        Bitmap decoded;
        try (InputStream stream = openInputStream(source)) {
            decoded = BitmapFactory.decodeStream(stream, null, decodeOptions);
        }
        if (decoded == null) {
            throw new IOException("No se pudo decodificar la imagen");
        }

        Bitmap oriented = null;
        Bitmap finalBitmap = null;
        try {
            oriented = applyExifOrientation(decoded, orientation);
            if (oriented != decoded) {
                decoded.recycle();
                decoded = null;
            }
            finalBitmap = scaleDownIfNeeded(oriented, MAX_IMAGE_SIDE_PX);
            if (finalBitmap != oriented) {
                oriented.recycle();
                oriented = null;
            }

            File dir = ensureRecipesDir();
            File destination = new File(dir, UUID.randomUUID() + ".jpg");
            writeJpeg(finalBitmap, destination);
            return destination.getAbsolutePath();
        } finally {
            if (decoded != null && !decoded.isRecycled()) {
                decoded.recycle();
            }
            if (oriented != null && !oriented.isRecycled()) {
                oriented.recycle();
            }
            if (finalBitmap != null && !finalBitmap.isRecycled()) {
                finalBitmap.recycle();
            }
        }
    }

    /**
     * Decodifica una miniatura del archivo local respetando su orientación EXIF y ajustando su
     * lado mayor a {@code maxSidePx}. Devuelve {@code null} si el archivo no existe o no es legible.
     */
    @Nullable
    public Bitmap loadThumbnail(@Nullable String path, int maxSidePx) {
        if (path == null || path.trim().isEmpty() || maxSidePx <= 0) {
            return null;
        }
        File file = new File(path);
        if (!file.isFile()) {
            return null;
        }

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }

        BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
        decodeOptions.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSidePx);
        Bitmap decoded = BitmapFactory.decodeFile(file.getAbsolutePath(), decodeOptions);
        if (decoded == null) {
            return null;
        }

        int orientation = readExifOrientationFromFile(file);
        Bitmap oriented = applyExifOrientation(decoded, orientation);
        if (oriented != decoded) {
            decoded.recycle();
        }
        Bitmap scaled = scaleDownIfNeeded(oriented, maxSidePx);
        if (scaled != oriented) {
            oriented.recycle();
        }
        return scaled;
    }

    /** Elimina el archivo únicamente si se encuentra dentro de {@code filesDir/recetas/}. */
    public boolean delete(@Nullable String path) {
        if (path == null || path.trim().isEmpty()) {
            return false;
        }
        try {
            File recipesDir = new File(appContext.getFilesDir(), RECIPES_DIR).getCanonicalFile();
            File target = new File(path).getCanonicalFile();
            if (!isInsideDirectory(recipesDir, target)) {
                return false;
            }
            return target.isFile() && target.delete();
        } catch (IOException e) {
            return false;
        }
    }

    private File ensureRecipesDir() throws IOException {
        File dir = new File(appContext.getFilesDir(), RECIPES_DIR);
        if (!dir.exists() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("No se pudo crear el directorio de recetas");
        }
        return dir;
    }

    private InputStream openInputStream(Uri source) throws IOException {
        ContentResolver resolver = appContext.getContentResolver();
        InputStream stream = resolver.openInputStream(source);
        if (stream == null) {
            throw new IOException("No se pudo abrir la imagen seleccionada");
        }
        return stream;
    }

    private BitmapFactory.Options readBounds(Uri source) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream stream = openInputStream(source)) {
            BitmapFactory.decodeStream(stream, null, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw new IOException("El archivo seleccionado no es una imagen válida");
        }
        return options;
    }

    private int readExifOrientation(Uri source) throws IOException {
        try (InputStream stream = openInputStream(source)) {
            ExifInterface exif = new ExifInterface(stream);
            return exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
            );
        } catch (IOException e) {
            throw e;
        } catch (RuntimeException e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    private int readExifOrientationFromFile(File file) {
        try {
            ExifInterface exif = new ExifInterface(file.getAbsolutePath());
            return exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
            );
        } catch (IOException | RuntimeException e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    private static int calculateInSampleSize(int width, int height, int maxSidePx) {
        int inSampleSize = 1;
        int longestSide = Math.max(width, height);
        while ((longestSide / (inSampleSize * 2)) >= maxSidePx) {
            inSampleSize *= 2;
        }
        return inSampleSize;
    }

    private static Bitmap applyExifOrientation(Bitmap source, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270f);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.postScale(1f, -1f);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                matrix.postRotate(90f);
                matrix.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                matrix.postRotate(270f);
                matrix.postScale(-1f, 1f);
                break;
            default:
                return source;
        }
        return Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
    }

    private static Bitmap scaleDownIfNeeded(Bitmap source, int maxSidePx) {
        int width = source.getWidth();
        int height = source.getHeight();
        int longestSide = Math.max(width, height);
        if (longestSide <= maxSidePx) {
            return source;
        }
        int targetWidth;
        int targetHeight;
        if (width >= height) {
            targetWidth = maxSidePx;
            targetHeight = Math.max(1, Math.round((float) height * maxSidePx / width));
        } else {
            targetHeight = maxSidePx;
            targetWidth = Math.max(1, Math.round((float) width * maxSidePx / height));
        }
        return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true);
    }

    private static void writeJpeg(Bitmap bitmap, File destination) throws IOException {
        try (FileOutputStream out = new FileOutputStream(destination)) {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                throw new IOException("No se pudo comprimir la imagen como JPEG");
            }
            out.flush();
        } catch (IOException e) {
            if (destination.exists()) {
                destination.delete();
            }
            throw e;
        }
    }

    private static boolean isInsideDirectory(File directory, File candidate) {
        File parent = candidate.getParentFile();
        while (parent != null) {
            if (directory.equals(parent)) {
                return true;
            }
            parent = parent.getParentFile();
        }
        return false;
    }
}
