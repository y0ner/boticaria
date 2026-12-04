package dev.yoner.boticaria.data.images;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Pruebas unitarias de {@link PrescriptionImages} con gráficos nativos en Robolectric. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PrescriptionImagesTest {

    private Context context;
    private PrescriptionImages images;
    private final List<File> createdFiles = new ArrayList<>();

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        images = new PrescriptionImages(context);
    }

    @After
    public void tearDown() {
        for (File file : createdFiles) {
            if (file.exists()) {
                file.delete();
            }
        }
    }

    @Test
    public void importarImagenGrandeLaReduceA1600PxEnFilesDirRecetas() throws IOException {
        File sourceFile = writeTempJpeg("large_3000x2000.jpg", 3000, 2000);

        String importedPath = images.importImage(Uri.fromFile(sourceFile));
        File importedFile = new File(importedPath);
        createdFiles.add(importedFile);

        assertTrue(importedFile.exists());
        assertTrue(importedPath.endsWith(".jpg"));
        File expectedDir = new File(context.getFilesDir(), "recetas").getCanonicalFile();
        assertEquals(expectedDir, importedFile.getParentFile().getCanonicalFile());

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(importedPath, bounds);

        int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
        assertTrue("El lado mayor debe ser <= 1600 y fue " + maxSide, maxSide <= 1600);
        assertTrue(bounds.outWidth > bounds.outHeight);
    }

    @Test
    public void importarImagenConExifRotate90LaDejaVertical() throws IOException {
        File sourceFile = writeTempJpeg("landscape_with_exif.jpg", 1200, 800);
        ExifInterface exif = new ExifInterface(sourceFile.getAbsolutePath());
        exif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                String.valueOf(ExifInterface.ORIENTATION_ROTATE_90)
        );
        exif.saveAttributes();

        String importedPath = images.importImage(Uri.fromFile(sourceFile));
        File importedFile = new File(importedPath);
        createdFiles.add(importedFile);

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(importedPath, bounds);

        assertTrue(
                "Se esperaba imagen vertical tras ROTATE_90, pero fue "
                        + bounds.outWidth + "x" + bounds.outHeight,
                bounds.outHeight > bounds.outWidth
        );

        Bitmap sourceThumb = images.loadThumbnail(sourceFile.getAbsolutePath(), 160);
        assertNotNull(sourceThumb);
        assertTrue(sourceThumb.getHeight() > sourceThumb.getWidth());
        assertTrue(Math.max(sourceThumb.getWidth(), sourceThumb.getHeight()) <= 160);
        sourceThumb.recycle();

        Bitmap thumb = images.loadThumbnail(importedPath, 160);
        assertNotNull(thumb);
        assertTrue(thumb.getHeight() > thumb.getWidth());
        assertTrue(Math.max(thumb.getWidth(), thumb.getHeight()) <= 160);
        thumb.recycle();
    }

    @Test
    public void deleteSoloBorraArchivosDentroDeFilesDirRecetas() throws IOException {
        File sourceFile = writeTempJpeg("to_delete.jpg", 600, 400);
        String importedPath = images.importImage(Uri.fromFile(sourceFile));
        File importedFile = new File(importedPath);
        assertTrue(importedFile.exists());

        assertTrue(images.delete(importedPath));
        assertFalse(importedFile.exists());

        File outsideFile = writeTempJpeg("outside.jpg", 200, 200);
        assertFalse(images.delete(outsideFile.getAbsolutePath()));
        assertTrue(outsideFile.exists());

        File traversalPath = new File(
                new File(context.getFilesDir(), "recetas"),
                "../" + outsideFile.getName()
        );
        File rootOutside = new File(context.getFilesDir(), "root_outside.jpg");
        try (FileOutputStream out = new FileOutputStream(rootOutside)) {
            out.write(1);
        }
        createdFiles.add(rootOutside);
        File traversalToRoot = new File(new File(context.getFilesDir(), "recetas"), "../root_outside.jpg");
        assertFalse(images.delete(traversalPath.getPath()));
        assertFalse(images.delete(traversalToRoot.getPath()));
        assertTrue(rootOutside.exists());
    }

    @Test
    public void newCameraFileYCameraUriUsanCacheDirCamaraYFileProvider() throws IOException {
        File camFile = images.newCameraFile();
        createdFiles.add(camFile);

        assertTrue(camFile.exists());
        assertEquals(0L, camFile.length());
        File expectedDir = new File(context.getCacheDir(), "camara").getCanonicalFile();
        assertEquals(expectedDir, camFile.getParentFile().getCanonicalFile());

        Uri uri = images.cameraUri(camFile);
        assertNotNull(uri);
        assertEquals(context.getPackageName() + ".archivos", uri.getAuthority());
    }

    private File writeTempJpeg(String name, int width, int height) throws IOException {
        File file = new File(context.getCacheDir(), name);
        createdFiles.add(file);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.WHITE);
        try (FileOutputStream out = new FileOutputStream(file)) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out));
            out.flush();
        } finally {
            bitmap.recycle();
        }
        return file;
    }
}
