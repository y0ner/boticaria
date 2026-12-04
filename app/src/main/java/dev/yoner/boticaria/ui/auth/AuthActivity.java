package dev.yoner.boticaria.ui.auth;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import dev.yoner.boticaria.BoticariaApp;
import dev.yoner.boticaria.MainActivity;
import dev.yoner.boticaria.R;
import dev.yoner.boticaria.databinding.ActivityAuthBinding;

import java.util.function.Consumer;

/** Pantalla inicial de ingreso, entrada con cuenta demo y registro local. */
public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (BoticariaApp.from(this).repository().hasSession()) {
            navigateToMain();
            return;
        }

        EdgeToEdge.enable(this);

        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        configureSystemBarIcons();

        applyWindowInsets();
        ViewCompat.setAccessibilityHeading(binding.formTitleText, true);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        setupInputs();
        setupListeners();
        observeViewModel();
    }

    private void configureSystemBarIcons() {
        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(!isNight);
            controller.setAppearanceLightNavigationBars(!isNight);
        }
    }

    private void applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom = Math.max(bars.bottom, ime.bottom);
            view.setPadding(bars.left, bars.top, bars.right, bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void setupInputs() {
        bindTextChange(binding.nameInput, viewModel::onNameChanged);
        bindTextChange(binding.emailInput, viewModel::onEmailChanged);
        bindTextChange(binding.phoneInput, viewModel::onPhoneChanged);
        bindTextChange(binding.addressInput, viewModel::onAddressChanged);
        bindTextChange(binding.passwordInput, viewModel::onPasswordChanged);

        binding.passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            boolean isDoneAction = actionId == EditorInfo.IME_ACTION_DONE;
            boolean isEnterKey = actionId == EditorInfo.IME_ACTION_UNSPECIFIED
                    && event != null
                    && event.getAction() == KeyEvent.ACTION_DOWN
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER;
            if (isDoneAction || isEnterKey) {
                submitForm();
                return true;
            }
            return false;
        });
    }

    private void setupListeners() {
        binding.primaryButton.setOnClickListener(v -> submitForm());
        binding.demoButton.setOnClickListener(v -> viewModel.loginDemo());
        binding.switchModeButton.setOnClickListener(v -> viewModel.toggleMode());
    }

    private void observeViewModel() {
        viewModel.mode().observe(this, this::applyMode);
        viewModel.loading().observe(this, isLoading ->
                updateLoadingState(Boolean.TRUE.equals(isLoading), viewModel.mode().getValue()));
        viewModel.nameError().observe(this, error -> applyFieldError(binding.nameLayout, error));
        viewModel.emailError().observe(this, error -> applyFieldError(binding.emailLayout, error));
        viewModel.phoneError().observe(this, error -> applyFieldError(binding.phoneLayout, error));
        viewModel.addressError().observe(this, error -> applyFieldError(binding.addressLayout, error));
        viewModel.passwordError().observe(this, error -> applyFieldError(binding.passwordLayout, error));
        viewModel.enterEvent().observe(this, event -> {
            if (event != null && Boolean.TRUE.equals(event.consume())) {
                navigateToMain();
            }
        });
        viewModel.messageEvent().observe(this, event -> {
            Integer messageRes = event != null ? event.consume() : null;
            if (messageRes != null && messageRes != 0) {
                Snackbar.make(binding.getRoot(), messageRes, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void applyMode(AuthViewModel.Mode mode) {
        boolean isRegister = mode == AuthViewModel.Mode.REGISTER;
        int registerVisibility = isRegister ? View.VISIBLE : View.GONE;
        binding.formTitleText.setText(isRegister ? R.string.auth_title_register : R.string.auth_title_login);
        binding.nameLayout.setVisibility(registerVisibility);
        binding.phoneLayout.setVisibility(registerVisibility);
        binding.addressLayout.setVisibility(registerVisibility);
        binding.passwordLayout.setHelperTextEnabled(isRegister);
        binding.passwordLayout.setHelperText(isRegister ? getString(R.string.auth_password_helper) : null);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            binding.passwordInput.setAutofillHints(isRegister ? "newPassword" : "password");
        }
        binding.demoButton.setVisibility(isRegister ? View.GONE : View.VISIBLE);
        binding.switchModeButton.setText(
                isRegister ? R.string.auth_switch_to_login : R.string.auth_switch_to_register
        );
        updateLoadingState(Boolean.TRUE.equals(viewModel.loading().getValue()), mode);
    }

    private void updateLoadingState(boolean isLoading, AuthViewModel.Mode mode) {
        boolean isRegister = mode == AuthViewModel.Mode.REGISTER;
        @StringRes int actionRes = isRegister ? R.string.auth_action_register : R.string.auth_action_login;
        binding.primaryButton.setEnabled(!isLoading);
        binding.demoButton.setEnabled(!isLoading);
        binding.switchModeButton.setEnabled(!isLoading);
        binding.progressIndicator.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            binding.primaryButton.setText(null);
            binding.primaryButton.setContentDescription(getString(R.string.auth_loading));
        } else {
            binding.primaryButton.setText(actionRes);
            binding.primaryButton.setContentDescription(null);
        }
    }

    private void applyFieldError(TextInputLayout layout, Integer errorRes) {
        int res = errorRes == null ? 0 : errorRes;
        if (res != 0) {
            layout.setError(getString(res));
            layout.setErrorEnabled(true);
        } else {
            layout.setError(null);
            layout.setErrorEnabled(false);
        }
    }

    private void submitForm() {
        AuthViewModel.Mode currentMode = viewModel.mode().getValue();
        if (currentMode == AuthViewModel.Mode.REGISTER) {
            viewModel.register(
                    textOf(binding.nameInput),
                    textOf(binding.emailInput),
                    textOf(binding.passwordInput),
                    textOf(binding.phoneInput),
                    textOf(binding.addressInput)
            );
        } else {
            viewModel.login(
                    textOf(binding.emailInput),
                    textOf(binding.passwordInput)
            );
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    private static void bindTextChange(TextInputEditText input, Consumer<String> listener) {
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Sin acción previa requerida al cambiar texto.
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // La actualización del borrador se procesa en afterTextChanged.
            }

            @Override
            public void afterTextChanged(Editable s) {
                listener.accept(s == null ? "" : s.toString());
            }
        });
    }

    private static String textOf(TextInputEditText input) {
        Editable text = input.getText();
        return text == null ? "" : text.toString();
    }
}
