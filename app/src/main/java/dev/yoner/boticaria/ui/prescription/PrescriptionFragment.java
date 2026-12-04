package dev.yoner.boticaria.ui.prescription;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.data.viewmodel.BoticariaViewModel;
import dev.yoner.boticaria.databinding.DialogPrescriptionConsentBinding;
import dev.yoner.boticaria.databinding.DialogPrescriptionDetailBinding;
import dev.yoner.boticaria.databinding.FragmentPrescriptionBinding;
import dev.yoner.boticaria.domain.PrescriptionState;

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

    // Ruta permanente de la imagen copiada en filesDir/recetas/
    private String savedImagePath = null;

    private final ActivityResultLauncher<Intent> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK
                        && result.getData() != null
                        && result.getData().getData() != null) {

                    Uri uri = result.getData().getData();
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

    @Nullable
    private String copyImageToInternalStorage(Uri uri) {
        try {
            File dir = new File(requireContext().getFilesDir(), "recetas");
            if (!dir.exists()) {
                dir.mkdirs();
            }

            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            File destFile = new File(dir, "rx_" + timestamp + ".jpg");

            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            if (inputStream == null) return null;

            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            inputStream.close();

            if (bitmap == null) return null;

            FileOutputStream outputStream = new FileOutputStream(destFile);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream);
            outputStream.flush();
            outputStream.close();
            bitmap.recycle();

            return destFile.getAbsolutePath();
        } catch (Exception e) {
            Log.e(TAG, "Error al copiar imagen al almacenamiento interno: " + e.getMessage(), e);
            return null;
        }
    }

    private void setupRecyclerView() {
        adapter = new PrescriptionAdapter(this::showPrescriptionDetails);
        binding.rvPrescriptionHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvPrescriptionHistory.setAdapter(adapter);
    }

    private void showPrescriptionDetails(Prescription p) {
        if (getContext() == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogPrescriptionDetailBinding db =
                DialogPrescriptionDetailBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());

        db.txtPrescriptionDetailTitle.setText(
                p.getTitle() != null && !p.getTitle().isEmpty() ? p.getTitle() : ("Receta #" + p.getId()));
        String dateText = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(new Date(p.getCreatedAt()));
        db.txtPrescriptionDetailDate.setText(dateText);
        db.txtPrescriptionDetailNotes.setText(
                p.getNotes() != null && !p.getNotes().isEmpty() ? p.getNotes() : "Sin notas adicionales"
        );

        PrescriptionState state = PrescriptionState.of(p.getOrderId(), null);
        if (state == PrescriptionState.AVAILABLE) {
            db.txtPrescriptionDetailStatus.setText("Disponible");
            db.txtPrescriptionDetailStatus.setTextColor(Color.parseColor("#388E3C"));
            db.txtPrescriptionDetailStatus.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
        } else {
            db.txtPrescriptionDetailStatus.setText("Adjunta al pedido #" + p.getOrderId());
            db.txtPrescriptionDetailStatus.setTextColor(Color.parseColor("#F57C00"));
            db.txtPrescriptionDetailStatus.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
        }

        loadPrescriptionImage(p.getImagePath(), db.imgPrescriptionDetailPreview);

        db.btnSelectPrescription.setOnClickListener(v -> {
            if (p.getOrderId() != null) {
                Toast.makeText(getContext(), "Esta receta ya fue usada en otro pedido.", Toast.LENGTH_SHORT).show();
                return;
            }
            viewModel.selectPrescription(p);
            Toast.makeText(getContext(), "Receta #" + p.getId() + " seleccionada para tu compra.", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        db.btnDeletePrescription.setOnClickListener(v ->
                new android.app.AlertDialog.Builder(getContext())
                        .setTitle("Eliminar receta")
                        .setMessage("¿Estás seguro de que deseas eliminar esta fórmula médica? Esta acción no se puede deshacer.")
                        .setPositiveButton("Eliminar", (dialogInterface, i) ->
                                viewModel.deletePrescription(p, new Callback<Void>() {
                                    @Override
                                    public void onSuccess(Void unused) {
                                        if (getContext() == null) return;
                                        Toast.makeText(getContext(), "Receta eliminada.", Toast.LENGTH_SHORT).show();
                                        dialog.dismiss();
                                    }

                                    @Override
                                    public void onError(int message) {
                                        if (getContext() == null) return;
                                        Toast.makeText(getContext(), getString(message), Toast.LENGTH_LONG).show();
                                    }
                                }))
                        .setNegativeButton("Cancelar", null)
                        .show()
        );

        db.btnDismissPrescriptionDetail.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void loadPrescriptionImage(String imagePath, ImageView imageView) {
        if (imagePath == null || imagePath.isEmpty()) {
            imageView.setImageResource(android.R.drawable.ic_menu_gallery);
            return;
        }

        if (imagePath.startsWith("drawable:") && getContext() != null) {
            String drawableName = imagePath.substring("drawable:".length());
            int resId = requireContext().getResources()
                    .getIdentifier(drawableName, "drawable", requireContext().getPackageName());
            if (resId != 0) {
                imageView.setImageResource(resId);
                return;
            }
        }

        if (imagePath.startsWith("/")) {
            File file = new File(imagePath);
            if (file.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(imagePath);
                if (bmp != null) {
                    imageView.setImageBitmap(bmp);
                    return;
                }
            }
        }

        imageView.setImageResource(android.R.drawable.ic_menu_gallery);
    }

    private void setupGalleryButton() {
        binding.imageContainer.setOnClickListener(v -> openGallery());
        binding.btnSimulateGallery.setOnClickListener(v -> openGallery());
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

        File f = new File(filePath);
        binding.txtImageFileName.setText(f.getName());

        binding.btnUpload.setEnabled(true);
        Toast.makeText(getContext(), "Imagen lista para guardar.", Toast.LENGTH_SHORT).show();
    }

    private void setupUploadButton() {
        binding.btnUpload.setOnClickListener(v -> {
            if (savedImagePath == null) {
                Toast.makeText(getContext(), "Primero selecciona una imagen de la galería.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!viewModel.hasSession()) {
                Toast.makeText(getContext(), "Inicia sesión para subir recetas.", Toast.LENGTH_SHORT).show();
                return;
            }
            showConsentDialog();
        });
    }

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

    private void performUpload() {
        if (savedImagePath == null) return;

        String notes = binding.etPrescriptionNotes.getText() != null
                ? binding.etPrescriptionNotes.getText().toString().trim()
                : "";

        binding.btnUpload.setEnabled(false);
        binding.btnSimulateGallery.setEnabled(false);
        binding.uploadProgressContainer.setVisibility(View.VISIBLE);
        binding.txtUploadStatus.setText("Guardando fórmula médica...");

        viewModel.addPrescription("Fórmula médica", savedImagePath, notes, new Callback<Prescription>() {
            @Override
            public void onSuccess(Prescription prescription) {
                if (getContext() == null) return;
                binding.uploadProgressContainer.setVisibility(View.GONE);
                binding.btnSimulateGallery.setEnabled(true);
                Toast.makeText(getContext(),
                        "Fórmula médica guardada (Receta #" + prescription.getId() + ")",
                        Toast.LENGTH_LONG).show();
                resetForm();
            }

            @Override
            public void onError(int message) {
                if (getContext() == null) return;
                binding.uploadProgressContainer.setVisibility(View.GONE);
                binding.btnSimulateGallery.setEnabled(true);
                binding.btnUpload.setEnabled(true);
                Toast.makeText(getContext(), getString(message), Toast.LENGTH_LONG).show();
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
