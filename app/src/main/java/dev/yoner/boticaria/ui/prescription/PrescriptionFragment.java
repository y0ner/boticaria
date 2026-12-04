package dev.yoner.boticaria.ui.prescription;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.images.PrescriptionImages;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.databinding.DialogPrescriptionConsentBinding;
import dev.yoner.boticaria.databinding.DialogPrescriptionDetailBinding;
import dev.yoner.boticaria.databinding.FragmentPrescriptionBinding;
import dev.yoner.boticaria.domain.PrescriptionState;
import dev.yoner.boticaria.ui.common.Dates;
import dev.yoner.boticaria.ui.common.Images;

import java.util.List;

/**
 * Pantalla de recetas médicas. Permite adjuntar fotos mediante cámara o galería sin pedir
 * permisos, registrar el consentimiento explícito y consultar o eliminar fórmulas disponibles.
 */
public class PrescriptionFragment extends Fragment {

    private FragmentPrescriptionBinding binding;
    private PrescriptionViewModel viewModel;
    private PrescriptionAdapter adapter;

    @Nullable
    private AlertDialog consentDialog;
    @Nullable
    private DialogPrescriptionConsentBinding consentBinding;
    @Nullable
    private String shownConsentPath;

    @Nullable
    private AlertDialog detailDialog;
    @Nullable
    private DialogPrescriptionDetailBinding detailBinding;
    private long shownDetailId = -1L;

    @Nullable
    private AlertDialog deleteConfirmDialog;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null && viewModel != null) {
                    viewModel.importFromUri(uri);
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), captured -> {
                if (viewModel != null) {
                    viewModel.onCameraCaptureResult(Boolean.TRUE.equals(captured));
                }
            });

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentPrescriptionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(PrescriptionViewModel.class);

        setupAccessibilityHeadings();
        setupRecyclerView();
        setupActions();
        observeViewModel();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        dismissDeleteConfirmDialog();
        dismissDetailDialogForViewDestroy();
        dismissConsentDialogForViewDestroy();
        if (binding != null) {
            binding.rvPrescriptions.setAdapter(null);
        }
        if (adapter != null) {
            adapter.release();
            adapter = null;
        }
        binding = null;
    }

    private void setupAccessibilityHeadings() {
        ViewCompat.setAccessibilityHeading(binding.txtTitle, true);
        ViewCompat.setAccessibilityHeading(binding.txtAttachHeading, true);
        ViewCompat.setAccessibilityHeading(binding.txtMyPrescriptionsHeading, true);
    }

    private void setupRecyclerView() {
        adapter = new PrescriptionAdapter(
                item -> viewModel.openDetail(item.getId()),
                new PrescriptionImages(requireContext())
        );
        binding.rvPrescriptions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPrescriptions.setAdapter(adapter);
    }

    private void setupActions() {
        binding.dropZone.setOnClickListener(v -> launchGalleryPicker());
        binding.btnGallery.setOnClickListener(v -> launchGalleryPicker());
        binding.btnTakePhoto.setOnClickListener(v -> startCameraFlow());
    }

    private void observeViewModel() {
        viewModel.items().observe(getViewLifecycleOwner(), this::renderItems);
        viewModel.importing().observe(getViewLifecycleOwner(), importing -> updateBusyUi());
        viewModel.saving().observe(getViewLifecycleOwner(), saving -> updateBusyUi());
        viewModel.cameraLaunchRequests().observe(getViewLifecycleOwner(), event -> {
            Uri uri = event != null ? event.consume() : null;
            if (uri != null) {
                launchCameraWithUri(uri);
            }
        });
        viewModel.pendingImport().observe(getViewLifecycleOwner(), this::renderConsentDialog);
        viewModel.detailItem().observe(getViewLifecycleOwner(), this::renderDetailDialog);
        viewModel.detailImage().observe(getViewLifecycleOwner(), this::renderDetailImage);
        viewModel.detailImageLoading().observe(getViewLifecycleOwner(), this::renderDetailImageLoading);
        viewModel.messages().observe(getViewLifecycleOwner(), event -> {
            Integer messageRes = event != null ? event.consume() : null;
            if (messageRes != null) {
                showSnackbar(messageRes);
            }
        });
    }

    private void renderItems(@Nullable List<PrescriptionItem> items) {
        if (binding == null || adapter == null) {
            return;
        }
        boolean empty = items == null || items.isEmpty();
        adapter.submitList(items);
        binding.rvPrescriptions.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private void updateBusyUi() {
        if (binding == null) {
            return;
        }
        boolean importing = Boolean.TRUE.equals(viewModel.importing().getValue());
        boolean saving = Boolean.TRUE.equals(viewModel.saving().getValue());
        boolean busy = importing || saving;

        binding.dropZone.setEnabled(!busy);
        binding.btnTakePhoto.setEnabled(!busy);
        binding.btnGallery.setEnabled(!busy);

        if (importing) {
            binding.progressContainer.setVisibility(View.VISIBLE);
            binding.txtProgressStatus.setText(R.string.rx_importing);
        } else if (saving) {
            binding.progressContainer.setVisibility(View.VISIBLE);
            binding.txtProgressStatus.setText(R.string.rx_saving);
        } else {
            binding.progressContainer.setVisibility(View.GONE);
        }

        updateConsentDialogSavingState();
    }

    private void launchGalleryPicker() {
        try {
            pickMediaLauncher.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                            .build()
            );
        } catch (ActivityNotFoundException e) {
            showSnackbar(R.string.rx_image_load_error);
        }
    }

    private void startCameraFlow() {
        Intent captureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (captureIntent.resolveActivity(requireContext().getPackageManager()) == null) {
            showSnackbar(R.string.rx_no_camera_app);
            return;
        }
        viewModel.requestCameraCapture();
    }

    private void launchCameraWithUri(@NonNull Uri uri) {
        try {
            takePictureLauncher.launch(uri);
        } catch (ActivityNotFoundException e) {
            viewModel.cancelPendingCamera();
            showSnackbar(R.string.rx_no_camera_app);
        }
    }

    private void renderConsentDialog(@Nullable PrescriptionViewModel.PendingImport pending) {
        if (pending == null) {
            dismissConsentDialogForViewDestroy();
            return;
        }
        if (consentDialog != null
                && consentDialog.isShowing()
                && pending.getImagePath().equals(shownConsentPath)) {
            updateConsentDialogSavingState();
            return;
        }

        dismissConsentDialogForViewDestroy();
        DialogPrescriptionConsentBinding db =
                DialogPrescriptionConsentBinding.inflate(getLayoutInflater());
        ViewCompat.setAccessibilityHeading(db.txtConsentTitle, true);

        if (pending.getPreview() != null && !pending.getPreview().isRecycled()) {
            db.imgConsentPreview.setImageBitmap(pending.getPreview());
        } else {
            db.imgConsentPreview.setImageResource(R.drawable.ic_file);
        }

        db.etTitle.setText(viewModel.getDraftTitle());
        if (db.etTitle.getText() != null && db.etTitle.getText().length() > 0) {
            db.etTitle.setSelection(db.etTitle.getText().length());
        }
        db.etNotes.setText(viewModel.getDraftNotes());
        db.checkboxConsent.setChecked(viewModel.isDraftConsent());

        db.etTitle.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                viewModel.setDraftTitle(s != null ? s.toString() : "");
                if (consentBinding != null) {
                    consentBinding.btnSave.setEnabled(viewModel.canSavePending());
                }
            }
        });

        db.etNotes.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                viewModel.setDraftNotes(s != null ? s.toString() : "");
            }
        });

        db.checkboxConsent.setOnCheckedChangeListener((buttonView, isChecked) -> {
            viewModel.setDraftConsent(isChecked);
            if (consentBinding != null) {
                consentBinding.btnSave.setEnabled(viewModel.canSavePending());
            }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(db.getRoot())
                .create();
        dialog.setOnCancelListener(d -> viewModel.cancelPendingImport());
        db.btnCancel.setOnClickListener(v -> dialog.cancel());
        db.btnSave.setOnClickListener(v -> viewModel.savePendingPrescription());

        consentBinding = db;
        consentDialog = dialog;
        shownConsentPath = pending.getImagePath();
        updateConsentDialogSavingState();
        dialog.show();
    }

    private void updateConsentDialogSavingState() {
        if (consentDialog == null || consentBinding == null) {
            return;
        }
        boolean saving = Boolean.TRUE.equals(viewModel.saving().getValue());
        consentDialog.setCancelable(!saving);
        consentBinding.etTitle.setEnabled(!saving);
        consentBinding.etNotes.setEnabled(!saving);
        consentBinding.checkboxConsent.setEnabled(!saving);
        consentBinding.btnCancel.setEnabled(!saving);
        consentBinding.btnSave.setEnabled(viewModel.canSavePending());
        consentBinding.savingProgressRow.setVisibility(saving ? View.VISIBLE : View.GONE);
    }

    private void renderDetailDialog(@Nullable PrescriptionItem item) {
        if (item == null) {
            dismissDeleteConfirmDialog();
            dismissDetailDialogForViewDestroy();
            return;
        }
        if (detailDialog != null && detailDialog.isShowing() && shownDetailId == item.getId()) {
            if (detailBinding != null) {
                bindDetailContent(detailBinding, item);
            }
            return;
        }

        dismissDetailDialogForViewDestroy();
        DialogPrescriptionDetailBinding db =
                DialogPrescriptionDetailBinding.inflate(getLayoutInflater());
        ViewCompat.setAccessibilityHeading(db.txtDetailTitle, true);
        bindDetailContent(db, item);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(db.getRoot())
                .create();
        dialog.setOnCancelListener(d -> viewModel.closeDetail());
        db.btnClose.setOnClickListener(v -> dialog.cancel());
        db.btnDelete.setOnClickListener(v -> confirmDelete(item));

        detailBinding = db;
        detailDialog = dialog;
        shownDetailId = item.getId();

        renderDetailImageLoading(viewModel.detailImageLoading().getValue());
        renderDetailImage(viewModel.detailImage().getValue());
        dialog.show();
    }

    private void bindDetailContent(
            @NonNull DialogPrescriptionDetailBinding db,
            @NonNull PrescriptionItem item
    ) {
        Context context = requireContext();
        Prescription prescription = item.getPrescription();

        db.txtDetailTitle.setText(PrescriptionAdapter.resolveTitle(context, prescription));
        db.txtDetailDate.setText(Dates.shortDate(context, prescription.getCreatedAt()));
        PrescriptionAdapter.applyStateBadge(db.txtDetailState, item);

        String notes = prescription.getNotes();
        if (notes == null || notes.trim().isEmpty()) {
            db.txtDetailNotes.setText(R.string.rx_detail_no_notes);
        } else {
            db.txtDetailNotes.setText(notes.trim());
        }

        int drawableRes = Images.drawableId(context, prescription.getImagePath());
        if (drawableRes != 0) {
            db.progressDetailImage.setVisibility(View.GONE);
            db.imgDetailPreview.setImageResource(drawableRes);
        }

        db.btnDelete.setVisibility(
                item.getState() == PrescriptionState.AVAILABLE ? View.VISIBLE : View.GONE
        );
    }

    private void renderDetailImageLoading(@Nullable Boolean loading) {
        if (detailBinding == null) {
            return;
        }
        PrescriptionItem current = viewModel.detailItem().getValue();
        if (current != null && Images.drawableId(requireContext(), current.getPrescription().getImagePath()) != 0) {
            detailBinding.progressDetailImage.setVisibility(View.GONE);
            return;
        }
        detailBinding.progressDetailImage.setVisibility(
                Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE
        );
    }

    private void renderDetailImage(@Nullable Bitmap bitmap) {
        if (detailBinding == null) {
            return;
        }
        PrescriptionItem current = viewModel.detailItem().getValue();
        if (current == null) {
            return;
        }
        if (Images.drawableId(requireContext(), current.getPrescription().getImagePath()) != 0) {
            return;
        }
        if (bitmap != null && !bitmap.isRecycled()) {
            detailBinding.imgDetailPreview.setImageBitmap(bitmap);
        } else if (!Boolean.TRUE.equals(viewModel.detailImageLoading().getValue())) {
            detailBinding.imgDetailPreview.setImageResource(R.drawable.ic_file);
        }
    }

    private void confirmDelete(@NonNull PrescriptionItem item) {
        dismissDeleteConfirmDialog();
        String title = PrescriptionAdapter.resolveTitle(requireContext(), item.getPrescription());
        deleteConfirmDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.rx_delete_confirm_title)
                .setMessage(getString(R.string.rx_delete_confirm_message, title))
                .setPositiveButton(R.string.rx_delete, (d, which) ->
                        viewModel.deletePrescription(item.getId()))
                .setNegativeButton(R.string.rx_cancel, null)
                .show();
    }

    private void dismissConsentDialogForViewDestroy() {
        if (consentDialog != null) {
            consentDialog.setOnCancelListener(null);
            consentDialog.dismiss();
            consentDialog = null;
        }
        consentBinding = null;
        shownConsentPath = null;
    }

    private void dismissDetailDialogForViewDestroy() {
        if (detailDialog != null) {
            detailDialog.setOnCancelListener(null);
            detailDialog.dismiss();
            detailDialog = null;
        }
        detailBinding = null;
        shownDetailId = -1L;
    }

    private void dismissDeleteConfirmDialog() {
        if (deleteConfirmDialog != null) {
            deleteConfirmDialog.dismiss();
            deleteConfirmDialog = null;
        }
    }

    private void showSnackbar(@StringRes int messageRes) {
        if (binding == null) {
            return;
        }
        Snackbar snackbar = Snackbar.make(binding.getRoot(), messageRes, Snackbar.LENGTH_SHORT);
        View bottomNav = requireActivity().findViewById(R.id.bottomNavigation);
        if (bottomNav != null) {
            snackbar.setAnchorView(bottomNav);
        }
        snackbar.show();
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }
    }
}
