package dev.yoner.boticaria.ui.prescription;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.graphics.Color;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.DialogPrescriptionConsentBinding;
import dev.yoner.boticaria.databinding.FragmentPrescriptionBinding;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PrescriptionFragment extends Fragment {

    private static final String TAG = "PrescriptionFragment";

    private FragmentPrescriptionBinding binding;
    private BoticariaViewModel viewModel;
    private PrescriptionAdapter adapter;

    // Ruta PERMANENTE de la imagen copiada al almacenamiento interno de la app
    private String savedImagePath = null;

    // Launcher para solicitar permiso de galería
    private final ActivityResultLauncher<String[]> permissionLauncher =
        registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            boolean granted = false;
            for (Boolean value : result.values()) {
                if (value) { granted = true; break; }
            }
            if (granted) {
                openGallery();
            } else {
                Toast.makeText(getContext(),
                    "Se necesita permiso para acceder a la galería.",
                    Toast.LENGTH_LONG).show();
            }
        });

    // Launcher para abrir la galería y obtener la imagen seleccionada
    private final ActivityResultLauncher<Intent> galleryLauncher =
        registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == android.app.Activity.RESULT_OK
                    && result.getData() != null
                    && result.getData().getData() != null) {

                Uri uri = result.getData().getData();
                // Copiar inmediatamente la imagen al almacenamiento interno de la app
                // para que la ruta sea permanente y no expire.
                String copiedPath = copyImageToInternalStorage(uri);
                if (copiedPath != null) {
                    loadImagePreview(copiedPath);
                } else {
                    Toast.makeText(getContext(),
                        "No se pudo cargar la imagen. Intenta de nuevo.",
                        Toast.LENGTH_SHORT).show();
                }
            }
        });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPrescriptionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(BoticariaViewModel.class);
        setupRecyclerView();
        setupGalleryButton();
        setupUploadButton();
        observeViewModel();
    }

    // ──────────────────────────────────────────
    //  COPIAR IMAGEN AL ALMACENAMIENTO INTERNO
    // ──────────────────────────────────────────
    /**
     * Copia la imagen seleccionada de la galería al directorio privado de la app.
     * Esto garantiza que la imagen esté disponible aunque el usuario reinicie el teléfono
     * o la URI original del proveedor de medios expire.
     *
     * @param uri URI del proveedor de medios (content://)
     * @return Ruta absoluta al archivo copiado, o null si falló la copia.
     */
    @Nullable
    private String copyImageToInternalStorage(Uri uri) {
        try {
            // Crear directorio de recetas si no existe
            File dir = new File(requireContext().getFilesDir(), "prescriptions");
            if (!dir.exists()) dir.mkdirs();

            // Generar nombre único para el archivo
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            File destFile = new File(dir, "rx_" + timestamp + ".jpg");

            // Abrir stream de la URI de contenido
            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            if (inputStream == null) return null;

            // Decodificar y recomprimir la imagen para optimizar el tamaño en disco
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            inputStream.close();

            if (bitmap == null) return null;

            FileOutputStream outputStream = new FileOutputStream(destFile);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream);
            outputStream.flush();
            outputStream.close();
            bitmap.recycle();

            Log.d(TAG, "Imagen copiada al almacenamiento interno: " + destFile.getAbsolutePath());
            return destFile.getAbsolutePath();

        } catch (Exception e) {
            Log.e(TAG, "Error al copiar imagen al almacenamiento interno: " + e.getMessage(), e);
            return null;
        }
    }

    // ──────────────────────────────────────────
    //  RECYCLER VIEW
    // ──────────────────────────────────────────
    private void setupRecyclerView() {
        adapter = new PrescriptionAdapter(p -> showPrescriptionDetails(p));
        binding.rvPrescriptionHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvPrescriptionHistory.setAdapter(adapter);
    }

    private void showPrescriptionDetails(Prescription p) {
        if (getContext() == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dev.yoner.boticaria.databinding.DialogPrescriptionDetailBinding db =
            dev.yoner.boticaria.databinding.DialogPrescriptionDetailBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());

        // Configurar campos
        db.txtPrescriptionDetailTitle.setText("Receta #" + p.getId());
        db.txtPrescriptionDetailDate.setText(p.getUploadDate());
        db.txtPrescriptionDetailNotes.setText(
            p.getNotes() != null && !p.getNotes().isEmpty() ? p.getNotes() : "Sin notas adicionales"
        );

        // Badge de estado
        db.txtPrescriptionDetailStatus.setText(p.getStatus());
        if ("Aprobada".equalsIgnoreCase(p.getStatus())) {
            db.txtPrescriptionDetailStatus.setTextColor(Color.parseColor("#388E3C"));
            db.txtPrescriptionDetailStatus.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
        } else if ("Pendiente".equalsIgnoreCase(p.getStatus()) || "Subida".equalsIgnoreCase(p.getStatus())) {
            db.txtPrescriptionDetailStatus.setTextColor(Color.parseColor("#F57C00"));
            db.txtPrescriptionDetailStatus.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
        } else {
            db.txtPrescriptionDetailStatus.setTextColor(Color.parseColor("#D32F2F"));
            db.txtPrescriptionDetailStatus.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(Color.parseColor("#FFEBEE")));
        }

        // Cargar imagen de forma segura, sin crashear si el archivo ya no existe
        loadPrescriptionImage(p.getImageUrl(), db.imgPrescriptionDetailPreview);

        // Botón Seleccionar
        db.btnSelectPrescription.setOnClickListener(v -> {
            viewModel.selectPrescription(p);
            Toast.makeText(getContext(), "✅ Receta #" + p.getId() + " seleccionada para tu compra.", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        // Botón Eliminar
        db.btnDeletePrescription.setOnClickListener(v ->
            new android.app.AlertDialog.Builder(getContext())
                .setTitle("Eliminar receta")
                .setMessage("¿Estás seguro de que deseas eliminar esta fórmula médica? Esta acción no se puede deshacer.")
                .setPositiveButton("Eliminar", (dialogInterface, i) -> {
                    viewModel.deletePrescription(p, () -> {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), "Receta eliminada exitosamente.", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show()
        );

        // Botón Cerrar
        db.btnDismissPrescriptionDetail.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    /**
     * Carga una imagen de receta en un ImageView de forma segura.
     * Soporta rutas de archivo locales (ruta absoluta que empieza con "/"),
     * y URIs content:// como fallback. Si ninguna funciona, muestra
     * un ícono placeholder sin crashear.
     */
    private void loadPrescriptionImage(String imageUrl, android.widget.ImageView imageView) {
        if (imageUrl == null || imageUrl.isEmpty()) {
            imageView.setImageResource(android.R.drawable.ic_menu_gallery);
            return;
        }

        // 1. Ruta de archivo local absoluta (empieza con "/")
        if (imageUrl.startsWith("/")) {
            File file = new File(imageUrl);
            if (file.exists()) {
                try {
                    Bitmap bmp = BitmapFactory.decodeFile(imageUrl);
                    if (bmp != null) {
                        imageView.setImageBitmap(bmp);
                        return;
                    }
                } catch (Exception e) {
                    Log.w(TAG, "Error cargando imagen local: " + e.getMessage());
                }
            }
            // El archivo local no existe (ej. después de reinstalar), intentar con URL de red
            Log.w(TAG, "Archivo local no encontrado: " + imageUrl);
        }

        // 2. URL de Firebase Storage (https://firebasestorage.googleapis.com/...)
        //    o cualquier URL http/https — descargar en hilo background
        if (imageUrl.startsWith("https://") || imageUrl.startsWith("http://")) {
            imageView.setImageResource(android.R.drawable.ic_menu_gallery); // placeholder temporal
            new Thread(() -> {
                try {
                    java.net.URL url = new java.net.URL(imageUrl);
                    java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
                    connection.setDoInput(true);
                    connection.setConnectTimeout(8000);
                    connection.setReadTimeout(8000);
                    connection.connect();
                    InputStream input = connection.getInputStream();
                    final Bitmap bmp = BitmapFactory.decodeStream(input);
                    input.close();
                    connection.disconnect();
                    if (bmp != null && getActivity() != null) {
                        getActivity().runOnUiThread(() -> imageView.setImageBitmap(bmp));
                    }
                } catch (Exception e) {
                    Log.w(TAG, "Error descargando imagen desde URL: " + e.getMessage());
                }
            }).start();
            return;
        }

        // 3. URI content:// o file:// (esquema antiguo)
        if (!imageUrl.startsWith("camera_") && !imageUrl.startsWith("gallery_")) {
            try {
                Uri uri = Uri.parse(imageUrl);
                if ("file".equals(uri.getScheme())) {
                    File file = new File(uri.getPath());
                    if (file.exists()) {
                        Bitmap bmp = BitmapFactory.decodeFile(uri.getPath());
                        if (bmp != null) { imageView.setImageBitmap(bmp); return; }
                    }
                } else if ("content".equals(uri.getScheme())) {
                    try (InputStream is = requireContext().getContentResolver().openInputStream(uri)) {
                        if (is != null) {
                            Bitmap bmp = BitmapFactory.decodeStream(is);
                            if (bmp != null) { imageView.setImageBitmap(bmp); return; }
                        }
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "No se pudo cargar imagen desde URI: " + e.getMessage());
            }
        }

        // 4. Fallback: placeholder sin crashear
        imageView.setImageResource(android.R.drawable.ic_menu_gallery);
        Log.d(TAG, "Imagen no disponible, mostrando placeholder para: " + imageUrl);
    }


    // ──────────────────────────────────────────
    //  BOTÓN ABRIR GALERÍA
    // ──────────────────────────────────────────
    private void setupGalleryButton() {
        binding.imageContainer.setOnClickListener(v -> requestGalleryPermission());
        binding.btnSimulateGallery.setOnClickListener(v -> requestGalleryPermission());
    }

    private void requestGalleryPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            } else {
                permissionLauncher.launch(new String[]{Manifest.permission.READ_MEDIA_IMAGES});
            }
        } else {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            } else {
                permissionLauncher.launch(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE});
            }
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }

    private void loadImagePreview(String filePath) {
        savedImagePath = filePath;

        try {
            Bitmap bmp = BitmapFactory.decodeFile(filePath);
            if (bmp != null) {
                binding.imgPreview.setImageBitmap(bmp);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error mostrando preview: " + e.getMessage());
        }

        binding.imgPreview.setVisibility(View.VISIBLE);
        binding.placeholderContainer.setVisibility(View.GONE);
        binding.imgLoadedBadge.setVisibility(View.VISIBLE);

        // Mostrar nombre del archivo
        File f = new File(filePath);
        binding.txtImageFileName.setText(f.getName());

        binding.btnUpload.setEnabled(true);

        Toast.makeText(getContext(), "📷 Imagen lista para subir.", Toast.LENGTH_SHORT).show();
    }

    // ──────────────────────────────────────────
    //  BOTÓN SUBIR FÓRMULA
    // ──────────────────────────────────────────
    private void setupUploadButton() {
        binding.btnUpload.setOnClickListener(v -> {
            if (savedImagePath == null) {
                Toast.makeText(getContext(), "Primero selecciona una imagen de la galería.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (viewModel.getCurrentUser().getValue() == null) {
                Toast.makeText(getContext(), "Inicia sesión para subir recetas.", Toast.LENGTH_SHORT).show();
                return;
            }
            showConsentDialog();
        });
    }

    // ──────────────────────────────────────────
    //  DIÁLOGO LEGAL (Ley 1581 de 2012)
    // ──────────────────────────────────────────
    private void showConsentDialog() {
        if (getContext() == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogPrescriptionConsentBinding db = DialogPrescriptionConsentBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());

        db.checkboxConsent.setOnCheckedChangeListener((buttonView, isChecked) ->
            db.btnConsentAccept.setEnabled(isChecked));

        db.btnConsentDecline.setOnClickListener(v -> dialog.dismiss());

        db.btnConsentAccept.setOnClickListener(v -> {
            dialog.dismiss();
            performUpload();
        });

        dialog.show();
    }

    // ──────────────────────────────────────────
    //  SUBIDA REAL
    // ──────────────────────────────────────────
    private void performUpload() {
        if (savedImagePath == null) return;

        String notes = binding.etPrescriptionNotes.getText() != null
            ? binding.etPrescriptionNotes.getText().toString().trim()
            : "";

        binding.btnUpload.setEnabled(false);
        binding.btnSimulateGallery.setEnabled(false);
        binding.uploadProgressContainer.setVisibility(View.VISIBLE);
        binding.txtUploadStatus.setText("Guardando fórmula médica...");

        // Guardar la ruta local permanente (NO la URI temporal content://)
        viewModel.uploadPrescription(savedImagePath, notes, prescription -> {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    binding.uploadProgressContainer.setVisibility(View.GONE);
                    binding.btnSimulateGallery.setEnabled(true);

                    Toast.makeText(getContext(),
                        "✅ Fórmula médica guardada (Receta #" + prescription.getId() + ")",
                        Toast.LENGTH_LONG).show();

                    resetForm();
                });
            }
        });
    }

    private void resetForm() {
        savedImagePath = null;
        binding.imgPreview.setImageDrawable(null);
        binding.imgPreview.setVisibility(View.GONE);
        binding.placeholderContainer.setVisibility(View.VISIBLE);
        binding.imgLoadedBadge.setVisibility(View.GONE);
        binding.etPrescriptionNotes.setText("");
        binding.btnUpload.setEnabled(false);
    }

    // ──────────────────────────────────────────
    //  OBSERVAR VIEWMODEL
    // ──────────────────────────────────────────
    private void observeViewModel() {
        viewModel.getMyPrescriptions().observe(getViewLifecycleOwner(), prescriptions -> {
            if (prescriptions != null) {
                adapter.setPrescriptions(prescriptions);
                binding.txtNoPrescriptions.setVisibility(
                    prescriptions.isEmpty() ? View.VISIBLE : View.GONE);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
