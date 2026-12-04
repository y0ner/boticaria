package dev.yoner.boticaria.ui.profile;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import dev.yoner.boticaria.BuildConfig;
import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.prefs.ThemePrefs;
import dev.yoner.boticaria.databinding.FragmentProfileBinding;
import dev.yoner.boticaria.ui.auth.AuthActivity;

import java.util.Locale;

/** Pantalla de perfil de la usuaria: datos personales, tema, acerca de y cierre de sesión. */
public class ProfileFragment extends Fragment {

    private static final String REPO_URL = "https://github.com/y0ner/boticaria";
    private static final int[] THEME_MODES = {
            ThemePrefs.MODE_SYSTEM,
            ThemePrefs.MODE_LIGHT,
            ThemePrefs.MODE_DARK
    };

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;
    private boolean suppressTextWatchers;
    private Dialog activeDialog;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        ViewCompat.setAccessibilityHeading(binding.txtProfileSectionInfo, true);
        binding.txtAboutVersion.setText(getString(R.string.profile_about_version, BuildConfig.VERSION_NAME));

        observeViewModel();
        setupListeners();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        setupTextWatchers();
    }

    private void observeViewModel() {
        viewModel.currentUser().observe(getViewLifecycleOwner(), this::renderUserHeader);
        viewModel.name().observe(getViewLifecycleOwner(), value -> setTextIfChanged(binding.profileName, value));
        viewModel.phone().observe(getViewLifecycleOwner(), value -> setTextIfChanged(binding.profilePhone, value));
        viewModel.address().observe(getViewLifecycleOwner(), value -> setTextIfChanged(binding.profileAddress, value));

        viewModel.nameError().observe(getViewLifecycleOwner(), err -> applyFieldError(binding.tilProfileName, err));
        viewModel.phoneError().observe(getViewLifecycleOwner(), err -> applyFieldError(binding.tilProfilePhone, err));
        viewModel.addressError().observe(getViewLifecycleOwner(), err -> applyFieldError(binding.tilProfileAddress, err));

        viewModel.canSave().observe(getViewLifecycleOwner(), enabled ->
                binding.btnSaveProfile.setEnabled(Boolean.TRUE.equals(enabled)));
        viewModel.saving().observe(getViewLifecycleOwner(), isSaving ->
                binding.btnSaveProfile.setText(Boolean.TRUE.equals(isSaving)
                        ? R.string.profile_saving
                        : R.string.profile_save_changes));

        viewModel.themeMode().observe(getViewLifecycleOwner(), mode -> {
            int resolved = mode != null ? mode : ThemePrefs.MODE_SYSTEM;
            binding.txtThemeValue.setText(themeLabelRes(resolved));
        });

        viewModel.messageEvent().observe(getViewLifecycleOwner(), event -> {
            if (event == null) {
                return;
            }
            Integer messageRes = event.consume();
            if (messageRes != null && messageRes != 0) {
                showSnackbar(messageRes);
            }
        });

        viewModel.loggedOutEvent().observe(getViewLifecycleOwner(), event -> {
            if (event == null) {
                return;
            }
            if (Boolean.TRUE.equals(event.consume())) {
                openAuthAndClearTask();
            }
        });
    }

    private void setupListeners() {
        binding.btnSaveProfile.setOnClickListener(v -> {
            binding.getRoot().clearFocus();
            viewModel.save();
        });
        binding.rowTheme.setOnClickListener(v -> showThemeDialog());
        binding.rowAbout.setOnClickListener(v -> showAboutDialog());
        binding.btnLogout.setOnClickListener(v -> showLogoutConfirmDialog());
    }

    private void setupTextWatchers() {
        attachDraftWatcher(binding.profileName, value -> viewModel.setName(value));
        attachDraftWatcher(binding.profilePhone, value -> viewModel.setPhone(value));
        attachDraftWatcher(binding.profileAddress, value -> viewModel.setAddress(value));
    }

    private void attachDraftWatcher(EditText editText, DraftChangeListener listener) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!suppressTextWatchers) {
                    listener.onChanged(s != null ? s.toString() : "");
                }
            }
        });
    }

    private void renderUserHeader(@Nullable User user) {
        if (user == null) {
            binding.txtProfileInitials.setText("");
            binding.txtProfileNameHeader.setText("");
            binding.txtProfileEmailHeader.setText("");
            return;
        }
        binding.txtProfileInitials.setText(extractInitial(user.getName()));
        binding.txtProfileNameHeader.setText(user.getName());
        binding.txtProfileEmailHeader.setText(user.getEmail());
    }

    private void setTextIfChanged(EditText editText, @Nullable String value) {
        String target = value == null ? "" : value;
        String current = editText.getText() == null ? "" : editText.getText().toString();
        if (current.equals(target)) {
            return;
        }
        suppressTextWatchers = true;
        try {
            editText.setText(target);
            editText.setSelection(target.length());
        } finally {
            suppressTextWatchers = false;
        }
    }

    private void applyFieldError(TextInputLayout layout, @Nullable Integer errorRes) {
        if (errorRes == null || errorRes == 0) {
            layout.setError(null);
            layout.setErrorEnabled(false);
        } else {
            layout.setErrorEnabled(true);
            layout.setError(getString(errorRes));
        }
    }

    private void showThemeDialog() {
        if (!isAdded()) {
            return;
        }
        CharSequence[] options = new CharSequence[] {
                getString(R.string.profile_theme_system),
                getString(R.string.profile_theme_light),
                getString(R.string.profile_theme_dark)
        };
        Integer current = viewModel.themeMode().getValue();
        int currentMode = current != null ? current : ThemePrefs.MODE_SYSTEM;
        int checkedItem = indexOfThemeMode(currentMode);
        dismissActiveDialog();
        activeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_theme_dialog_title)
                .setSingleChoiceItems(options, checkedItem, (dialog, which) -> {
                    viewModel.setThemeMode(THEME_MODES[which]);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.profile_cancel, null)
                .show();
    }

    private static int indexOfThemeMode(int mode) {
        for (int i = 0; i < THEME_MODES.length; i++) {
            if (THEME_MODES[i] == mode) {
                return i;
            }
        }
        return 0;
    }

    private void showAboutDialog() {
        if (!isAdded()) {
            return;
        }
        dismissActiveDialog();
        activeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_about)
                .setMessage(R.string.profile_about_message)
                .setNeutralButton(R.string.profile_view_code, (dialog, which) -> openRepositoryUrl())
                .setPositiveButton(R.string.profile_close, null)
                .show();
    }

    private void showLogoutConfirmDialog() {
        if (!isAdded()) {
            return;
        }
        dismissActiveDialog();
        activeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_logout_confirm_title)
                .setMessage(R.string.profile_logout_confirm_message)
                .setNegativeButton(R.string.profile_cancel, null)
                .setPositiveButton(R.string.profile_logout, (dialog, which) -> viewModel.logout())
                .show();
    }

    private void openRepositoryUrl() {
        if (!isAdded()) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
            showSnackbar(R.string.profile_open_link_error);
        }
    }

    private void openAuthAndClearTask() {
        if (!isAdded()) {
            return;
        }
        Intent intent = new Intent(requireContext(), AuthActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    private void showSnackbar(@StringRes int messageRes) {
        if (binding == null || !isAdded()) {
            return;
        }
        Snackbar snackbar = Snackbar.make(binding.getRoot(), messageRes, Snackbar.LENGTH_SHORT);
        View bottomNav = requireActivity().findViewById(R.id.bottomNavigation);
        if (bottomNav != null) {
            snackbar.setAnchorView(bottomNav);
        }
        snackbar.show();
    }

    private void dismissActiveDialog() {
        if (activeDialog != null) {
            if (activeDialog.isShowing()) {
                activeDialog.dismiss();
            }
            activeDialog = null;
        }
    }

    @StringRes
    private static int themeLabelRes(int mode) {
        switch (mode) {
            case ThemePrefs.MODE_LIGHT:
                return R.string.profile_theme_light;
            case ThemePrefs.MODE_DARK:
                return R.string.profile_theme_dark;
            default:
                return R.string.profile_theme_system;
        }
    }

    private static String extractInitial(@Nullable String name) {
        if (name == null) {
            return "";
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        int end = trimmed.offsetByCodePoints(0, 1);
        return trimmed.substring(0, end).toUpperCase(Locale.getDefault());
    }

    @Override
    public void onDestroyView() {
        dismissActiveDialog();
        super.onDestroyView();
        binding = null;
    }

    private interface DraftChangeListener {
        void onChanged(String value);
    }
}
