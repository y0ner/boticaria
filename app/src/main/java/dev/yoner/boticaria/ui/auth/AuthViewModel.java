package dev.yoner.boticaria.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import dev.yoner.boticaria.BoticariaApp;
import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.ui.common.Event;

import java.util.Objects;

/** ViewModel de la pantalla de ingreso y registro con estado de modo, carga y errores por campo. */
public class AuthViewModel extends AndroidViewModel {

    /** Modo activo del formulario de autenticación. */
    public enum Mode {
        LOGIN,
        REGISTER
    }

    private final BoticariaRepository repository;

    private final MutableLiveData<Mode> mode = new MutableLiveData<>(Mode.LOGIN);
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(Boolean.FALSE);
    private final MutableLiveData<String> email = new MutableLiveData<>("");
    private final MutableLiveData<Integer> nameError = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> emailError = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> phoneError = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> addressError = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> passwordError = new MutableLiveData<>(0);
    private final MutableLiveData<Event<Boolean>> enterEvent = new MutableLiveData<>();
    private final MutableLiveData<Event<Integer>> messageEvent = new MutableLiveData<>();

    private String nameDraft = "";
    private String emailDraft = "";
    private String phoneDraft = "";
    private String addressDraft = "";
    private String passwordDraft = "";

    public AuthViewModel(@NonNull Application application) {
        this(
                application,
                BoticariaApp.from(application).repository(),
                BoticariaApp.from(application).cart()
        );
    }

    public AuthViewModel(@NonNull Application application,
                         @NonNull BoticariaRepository repository,
                         @NonNull CartStore cart) {
        super(application);
        this.repository = Objects.requireNonNull(repository, "repository requerido");
        Objects.requireNonNull(cart, "cart requerido");
    }

    public LiveData<Mode> mode() {
        return mode;
    }

    public LiveData<Boolean> loading() {
        return loading;
    }

    public LiveData<String> email() {
        return email;
    }

    public LiveData<Integer> nameError() {
        return nameError;
    }

    public LiveData<Integer> emailError() {
        return emailError;
    }

    public LiveData<Integer> phoneError() {
        return phoneError;
    }

    public LiveData<Integer> addressError() {
        return addressError;
    }

    public LiveData<Integer> passwordError() {
        return passwordError;
    }

    public LiveData<Event<Boolean>> enterEvent() {
        return enterEvent;
    }

    public LiveData<Event<Integer>> messageEvent() {
        return messageEvent;
    }

    /** Alterna entre ingreso y registro conservando el correo escrito. */
    public void toggleMode() {
        Mode current = mode.getValue();
        setMode(current == Mode.REGISTER ? Mode.LOGIN : Mode.REGISTER);
    }

    /** Cambia el modo activo si no hay una operación en curso y limpia errores previos. */
    public void setMode(@NonNull Mode target) {
        Objects.requireNonNull(target, "mode requerido");
        if (isLoading() || mode.getValue() == target) {
            return;
        }
        clearErrors();
        mode.setValue(target);
    }

    public void onNameChanged(String value) {
        String next = safe(value);
        if (!next.equals(nameDraft)) {
            nameDraft = next;
            clearError(nameError);
        }
    }

    public void onEmailChanged(String value) {
        String next = safe(value);
        if (!next.equals(emailDraft)) {
            emailDraft = next;
            email.setValue(next);
            clearError(emailError);
        }
    }

    public void onPhoneChanged(String value) {
        String next = safe(value);
        if (!next.equals(phoneDraft)) {
            phoneDraft = next;
            clearError(phoneError);
        }
    }

    public void onAddressChanged(String value) {
        String next = safe(value);
        if (!next.equals(addressDraft)) {
            addressDraft = next;
            clearError(addressError);
        }
    }

    public void onPasswordChanged(String value) {
        String next = safe(value);
        if (!next.equals(passwordDraft)) {
            passwordDraft = next;
            clearError(passwordError);
        }
    }

    /** Envía el formulario según el modo actual usando los valores guardados. */
    public void submit() {
        if (mode.getValue() == Mode.REGISTER) {
            register(nameDraft, emailDraft, passwordDraft, phoneDraft, addressDraft);
        } else {
            login(emailDraft, passwordDraft);
        }
    }

    /** Inicia sesión con correo y contraseña delegando la validación al repositorio. */
    public void login(String emailInput, String passwordInput) {
        if (isLoading()) {
            return;
        }
        emailDraft = safe(emailInput);
        email.setValue(emailDraft);
        passwordDraft = safe(passwordInput);

        clearErrors();
        loading.setValue(Boolean.TRUE);
        repository.login(emailDraft, passwordDraft, authCallback(Mode.LOGIN));
    }

    /** Inicia sesión directamente con la cuenta de demostración local. */
    public void loginDemo() {
        if (isLoading()) {
            return;
        }
        clearErrors();
        loading.setValue(Boolean.TRUE);
        repository.loginDemo(authCallback(Mode.LOGIN));
    }

    /** Registra una cuenta nueva delegando la validación y persistencia al repositorio. */
    public void register(String nameInput, String emailInput, String passwordInput,
                         String phoneInput, String addressInput) {
        if (isLoading()) {
            return;
        }
        nameDraft = safe(nameInput);
        emailDraft = safe(emailInput);
        email.setValue(emailDraft);
        passwordDraft = safe(passwordInput);
        phoneDraft = safe(phoneInput);
        addressDraft = safe(addressInput);

        clearErrors();
        loading.setValue(Boolean.TRUE);
        repository.register(
                nameDraft,
                emailDraft,
                passwordDraft,
                phoneDraft,
                addressDraft,
                authCallback(Mode.REGISTER)
        );
    }

    private Callback<User> authCallback(Mode operationMode) {
        return new Callback<User>() {
            @Override
            public void onSuccess(User value) {
                loading.setValue(Boolean.FALSE);
                enterEvent.setValue(new Event<>(Boolean.TRUE));
            }

            @Override
            public void onError(@StringRes int message) {
                loading.setValue(Boolean.FALSE);
                assignError(message, operationMode);
            }
        };
    }

    private void assignError(@StringRes int message, Mode operationMode) {
        if (message == R.string.error_invalid_email || message == R.string.error_email_taken) {
            emailError.setValue(message);
        } else if (message == R.string.error_weak_password
                || message == R.string.error_invalid_credentials) {
            passwordError.setValue(message);
        } else if (message == R.string.error_required_fields) {
            MutableLiveData<Integer> target = firstEmptyFieldError(operationMode);
            if (target != null) {
                target.setValue(message);
            } else {
                messageEvent.setValue(new Event<>(message));
            }
        } else {
            messageEvent.setValue(new Event<>(message));
        }
    }

    private MutableLiveData<Integer> firstEmptyFieldError(Mode operationMode) {
        if (operationMode == Mode.REGISTER) {
            if (isTrimmedEmpty(nameDraft)) {
                return nameError;
            }
            if (isTrimmedEmpty(emailDraft)) {
                return emailError;
            }
            if (isTrimmedEmpty(phoneDraft)) {
                return phoneError;
            }
            if (isTrimmedEmpty(addressDraft)) {
                return addressError;
            }
            if (isTrimmedEmpty(passwordDraft)) {
                return passwordError;
            }
            return null;
        }
        if (isTrimmedEmpty(emailDraft)) {
            return emailError;
        }
        if (passwordDraft.isEmpty()) {
            return passwordError;
        }
        return null;
    }

    private void clearErrors() {
        clearError(nameError);
        clearError(emailError);
        clearError(phoneError);
        clearError(addressError);
        clearError(passwordError);
    }

    private void clearError(MutableLiveData<Integer> target) {
        Integer current = target.getValue();
        if (current == null || current != 0) {
            target.setValue(0);
        }
    }

    private boolean isLoading() {
        return Boolean.TRUE.equals(loading.getValue());
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static boolean isTrimmedEmpty(String value) {
        return value.trim().isEmpty();
    }
}
