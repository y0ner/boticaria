package dev.yoner.boticaria.ui.profile;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;

import dev.yoner.boticaria.BoticariaApp;
import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.model.User;
import dev.yoner.boticaria.data.prefs.ThemePrefs;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.ui.common.Event;

import java.util.Objects;

/** ViewModel de la pantalla de perfil: edición de datos, tema y cierre de sesión. */
public class ProfileViewModel extends AndroidViewModel {

    private final BoticariaRepository repository;
    private final CartStore cart;
    private final ThemePrefs themePrefs;

    private final LiveData<User> currentUser;
    private final MutableLiveData<String> name = new MutableLiveData<>("");
    private final MutableLiveData<String> phone = new MutableLiveData<>("");
    private final MutableLiveData<String> address = new MutableLiveData<>("");
    private final MutableLiveData<Integer> nameError = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> phoneError = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> addressError = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> hasChanges = new MutableLiveData<>(Boolean.FALSE);
    private final MutableLiveData<Boolean> canSave = new MutableLiveData<>(Boolean.FALSE);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(Boolean.FALSE);
    private final MutableLiveData<Integer> themeMode = new MutableLiveData<>();
    private final MutableLiveData<Event<Integer>> messageEvent = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> loggedOutEvent = new MutableLiveData<>();

    private User loadedUser;
    private long loadedUserId = -1L;

    private final Observer<User> userObserver = this::onUserChanged;

    /** Constructor estándar usado por {@link androidx.lifecycle.ViewModelProvider}. */
    public ProfileViewModel(@NonNull Application application) {
        this(
                application,
                BoticariaApp.from(application).repository(),
                BoticariaApp.from(application).cart(),
                BoticariaApp.from(application).themePrefs()
        );
    }

    /** Constructor común de pruebas sin preferencias de tema explícitas. */
    public ProfileViewModel(@NonNull Application application,
                            @NonNull BoticariaRepository repository,
                            @NonNull CartStore cart) {
        this(
                application,
                repository,
                cart,
                BoticariaApp.from(application).themePrefs()
        );
    }

    /** Constructor completo para pruebas unitarias con todas las dependencias inyectadas. */
    public ProfileViewModel(@NonNull Application application,
                            @NonNull BoticariaRepository repository,
                            @NonNull CartStore cart,
                            @NonNull ThemePrefs themePrefs) {
        super(application);
        this.repository = Objects.requireNonNull(repository, "repository requerido");
        this.cart = Objects.requireNonNull(cart, "cart requerido");
        this.themePrefs = Objects.requireNonNull(themePrefs, "themePrefs requerido");
        this.currentUser = repository.currentUser();
        this.themeMode.setValue(themePrefs.mode());
        this.currentUser.observeForever(userObserver);
    }

    @Override
    protected void onCleared() {
        currentUser.removeObserver(userObserver);
        super.onCleared();
    }

    /** Usuaria autenticada actualmente o {@code null} si no hay sesión. */
    public LiveData<User> currentUser() {
        return currentUser;
    }

    /** Borrador editable del nombre. */
    public LiveData<String> name() {
        return name;
    }

    /** Borrador editable del teléfono. */
    public LiveData<String> phone() {
        return phone;
    }

    /** Borrador editable de la dirección de envío. */
    public LiveData<String> address() {
        return address;
    }

    /** Recurso de error del campo nombre o {@code null} si es válido. */
    public LiveData<Integer> nameError() {
        return nameError;
    }

    /** Recurso de error del campo teléfono o {@code null} si es válido. */
    public LiveData<Integer> phoneError() {
        return phoneError;
    }

    /** Recurso de error del campo dirección o {@code null} si es válido. */
    public LiveData<Integer> addressError() {
        return addressError;
    }

    /** Indica si el borrador difiere de los datos persistidos. */
    public LiveData<Boolean> hasChanges() {
        return hasChanges;
    }

    /** Indica si hay cambios válidos listos para guardar. */
    public LiveData<Boolean> canSave() {
        return canSave;
    }

    /** Indica si se está guardando el perfil en la base local. */
    public LiveData<Boolean> saving() {
        return saving;
    }

    /** Modo de tema seleccionado ({@link ThemePrefs#MODE_SYSTEM}, LIGHT o DARK). */
    public LiveData<Integer> themeMode() {
        return themeMode;
    }

    /** Evento de mensaje para mostrar en {@code Snackbar}. */
    public LiveData<Event<Integer>> messageEvent() {
        return messageEvent;
    }

    /** Evento emitido tras cerrar sesión y limpiar el carrito. */
    public LiveData<Event<Boolean>> loggedOutEvent() {
        return loggedOutEvent;
    }

    /** Actualiza el borrador de nombre y valida que no quede vacío. */
    public void setName(@Nullable String value) {
        updateField(name, nameError, value);
    }

    /** Actualiza el borrador de teléfono y valida que no quede vacío. */
    public void setPhone(@Nullable String value) {
        updateField(phone, phoneError, value);
    }

    /** Actualiza el borrador de dirección y valida que no quede vacío. */
    public void setAddress(@Nullable String value) {
        updateField(address, addressError, value);
    }

    /** Valida el borrador y guarda los cambios si difieren del perfil almacenado. */
    public void save() {
        if (Boolean.TRUE.equals(saving.getValue())) {
            return;
        }
        if (loadedUser == null) {
            messageEvent.setValue(new Event<>(R.string.error_no_session));
            return;
        }

        String cleanName = trimToEmpty(name.getValue());
        String cleanPhone = trimToEmpty(phone.getValue());
        String cleanAddress = trimToEmpty(address.getValue());

        if (!validateRequiredFields(cleanName, cleanPhone, cleanAddress)) {
            return;
        }
        if (!hasDraftChangesAgainst(loadedUser)) {
            return;
        }

        saving.setValue(true);
        recomputeState();
        repository.updateProfile(cleanName, cleanPhone, cleanAddress, new Callback<User>() {
            @Override
            public void onSuccess(User updated) {
                saving.setValue(false);
                if (updated != null) {
                    loadedUser = updated;
                    loadedUserId = updated.getId();
                    setDraftValues(updated);
                }
                clearErrors();
                recomputeState();
                messageEvent.setValue(new Event<>(R.string.profile_saved));
            }

            @Override
            public void onError(int message) {
                saving.setValue(false);
                if (message == R.string.error_required_fields) {
                    validateRequiredFields(
                            trimToEmpty(name.getValue()),
                            trimToEmpty(phone.getValue()),
                            trimToEmpty(address.getValue())
                    );
                } else {
                    messageEvent.setValue(new Event<>(message));
                }
                recomputeState();
            }
        });
    }

    /** Guarda y aplica el modo de tema elegido. */
    public void setThemeMode(int mode) {
        themePrefs.setMode(mode);
        themeMode.setValue(themePrefs.mode());
    }

    /** Cierra la sesión, vacía el carrito y notifica a la pantalla. */
    public void logout() {
        repository.logout();
        cart.clear();
        loggedOutEvent.setValue(new Event<>(Boolean.TRUE));
    }

    private void onUserChanged(@Nullable User user) {
        if (user == null) {
            loadedUser = null;
            loadedUserId = -1L;
            name.setValue("");
            phone.setValue("");
            address.setValue("");
            clearErrors();
            recomputeState();
            return;
        }

        boolean isNewUser = loadedUser == null || loadedUserId != user.getId();
        User previous = loadedUser;
        loadedUser = user;
        loadedUserId = user.getId();

        if (isNewUser || !hasDraftChangesAgainst(previous)) {
            setDraftValues(user);
            clearErrors();
        }
        recomputeState();
    }

    private void updateField(MutableLiveData<String> field,
                             MutableLiveData<Integer> errorField,
                             @Nullable String value) {
        String safe = value == null ? "" : value;
        if (!safe.equals(field.getValue())) {
            field.setValue(safe);
        }
        if (loadedUser != null) {
            errorField.setValue(safe.trim().isEmpty() ? R.string.error_required_fields : null);
        }
        recomputeState();
    }

    private void setDraftValues(@NonNull User user) {
        name.setValue(trimToEmpty(user.getName()));
        phone.setValue(trimToEmpty(user.getPhone()));
        address.setValue(trimToEmpty(user.getAddress()));
    }

    private void clearErrors() {
        nameError.setValue(null);
        phoneError.setValue(null);
        addressError.setValue(null);
    }

    private boolean validateRequiredFields(String cleanName, String cleanPhone, String cleanAddress) {
        Integer nErr = cleanName.isEmpty() ? R.string.error_required_fields : null;
        Integer pErr = cleanPhone.isEmpty() ? R.string.error_required_fields : null;
        Integer aErr = cleanAddress.isEmpty() ? R.string.error_required_fields : null;
        nameError.setValue(nErr);
        phoneError.setValue(pErr);
        addressError.setValue(aErr);
        return nErr == null && pErr == null && aErr == null;
    }

    private void recomputeState() {
        boolean changed = hasDraftChangesAgainst(loadedUser);
        boolean allFilled = !trimToEmpty(name.getValue()).isEmpty()
                && !trimToEmpty(phone.getValue()).isEmpty()
                && !trimToEmpty(address.getValue()).isEmpty();
        boolean isSaving = Boolean.TRUE.equals(saving.getValue());
        hasChanges.setValue(changed);
        canSave.setValue(loadedUser != null && changed && allFilled && !isSaving);
    }

    private boolean hasDraftChangesAgainst(@Nullable User reference) {
        if (reference == null) {
            return false;
        }
        return !trimToEmpty(name.getValue()).equals(trimToEmpty(reference.getName()))
                || !trimToEmpty(phone.getValue()).equals(trimToEmpty(reference.getPhone()))
                || !trimToEmpty(address.getValue()).equals(trimToEmpty(reference.getAddress()));
    }

    private static String trimToEmpty(@Nullable String value) {
        return value == null ? "" : value.trim();
    }
}
