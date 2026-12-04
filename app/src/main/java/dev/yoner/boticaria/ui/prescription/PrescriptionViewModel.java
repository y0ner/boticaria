package dev.yoner.boticaria.ui.prescription;

import android.app.Application;
import android.graphics.Bitmap;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import dev.yoner.boticaria.BoticariaApp;
import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.cart.CartStore;
import dev.yoner.boticaria.data.images.PrescriptionImages;
import dev.yoner.boticaria.data.model.Order;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.data.repository.BoticariaRepository;
import dev.yoner.boticaria.data.repository.Callback;
import dev.yoner.boticaria.domain.OrderStage;
import dev.yoner.boticaria.domain.OrderStatusSimulator;
import dev.yoner.boticaria.domain.PrescriptionState;
import dev.yoner.boticaria.ui.common.Event;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;

/**
 * ViewModel de la pantalla de recetas médicas. Combina fórmulas y pedidos para derivar estados
 * reales, ejecuta la importación y decodificación fuera del hilo principal y gestiona el diálogo
 * de consentimiento y detalle.
 */
public class PrescriptionViewModel extends AndroidViewModel {

    private static final int CONSENT_PREVIEW_MAX_SIDE_PX = 600;
    private static final int DETAIL_PREVIEW_MAX_SIDE_PX = 1200;

    private final BoticariaRepository repository;
    private final LongSupplier clock;
    private final PrescriptionImages images;
    private final ExecutorService importExecutor;
    private final boolean ownsImportExecutor;
    private final AtomicBoolean cleared = new AtomicBoolean(false);

    private final MediatorLiveData<List<PrescriptionItem>> items = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> importing = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<PendingImport> pendingImport = new MutableLiveData<>(null);
    private final MutableLiveData<Long> selectedDetailId = new MutableLiveData<>(null);
    private final MediatorLiveData<PrescriptionItem> detailItem = new MediatorLiveData<>();
    private final MutableLiveData<Bitmap> detailImage = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> detailImageLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Uri>> cameraLaunchRequests = new MutableLiveData<>();
    private final MutableLiveData<Event<Integer>> messages = new MutableLiveData<>();

    @Nullable
    private List<Prescription> latestPrescriptions;
    @Nullable
    private List<Order> latestOrders;
    @Nullable
    private volatile File pendingCameraFile;
    @Nullable
    private volatile String detailImagePath;
    private final AtomicBoolean preparingCamera = new AtomicBoolean(false);

    private String draftTitle = "";
    private String draftNotes = "";
    private boolean draftConsent = false;

    /** Constructor estándar usado por {@code ViewModelProvider} en ejecución real. */
    public PrescriptionViewModel(@NonNull Application application) {
        this(
                application,
                BoticariaApp.from(application).repository(),
                BoticariaApp.from(application).cart(),
                System::currentTimeMillis
        );
    }

    /** Constructor estándar de pruebas con repositorio y carrito inyectados. */
    public PrescriptionViewModel(
            @NonNull Application application,
            @NonNull BoticariaRepository repository,
            @NonNull CartStore cart
    ) {
        this(application, repository, cart, System::currentTimeMillis);
    }

    /** Constructor de pruebas con reloj determinístico además de repositorio y carrito. */
    public PrescriptionViewModel(
            @NonNull Application application,
            @NonNull BoticariaRepository repository,
            @NonNull CartStore cart,
            @NonNull LongSupplier clock
    ) {
        this(
                application,
                repository,
                cart,
                clock,
                new PrescriptionImages(application),
                Executors.newSingleThreadExecutor(),
                true
        );
    }

    PrescriptionViewModel(
            @NonNull Application application,
            @NonNull BoticariaRepository repository,
            @NonNull CartStore cart,
            @NonNull LongSupplier clock,
            @NonNull PrescriptionImages images,
            @NonNull ExecutorService importExecutor,
            boolean ownsImportExecutor
    ) {
        super(application);
        Objects.requireNonNull(cart, "cart requerido");
        this.repository = Objects.requireNonNull(repository, "repository requerido");
        this.clock = Objects.requireNonNull(clock, "clock requerido");
        this.images = Objects.requireNonNull(images, "images requerido");
        this.importExecutor = Objects.requireNonNull(importExecutor, "importExecutor requerido");
        this.ownsImportExecutor = ownsImportExecutor;

        items.addSource(repository.prescriptions(), prescriptions -> {
            latestPrescriptions = prescriptions;
            recomputeItems();
        });
        items.addSource(repository.orders(), orders -> {
            latestOrders = orders;
            recomputeItems();
        });

        detailItem.addSource(items, list -> updateDetailItem());
        detailItem.addSource(selectedDetailId, id -> updateDetailItem());
    }

    /** Lista observable de fórmulas con su estado real calculado frente a los pedidos. */
    @NonNull
    public LiveData<List<PrescriptionItem>> items() {
        return items;
    }

    /** Indica si una imagen está siendo importada o procesada en segundo plano. */
    @NonNull
    public LiveData<Boolean> importing() {
        return importing;
    }

    /** Indica si la fórmula está siendo guardada en el repositorio. */
    @NonNull
    public LiveData<Boolean> saving() {
        return saving;
    }

    /** Imagen importada pendiente de consentimiento y título para guardar. */
    @NonNull
    public LiveData<PendingImport> pendingImport() {
        return pendingImport;
    }

    /** Elemento actualmente abierto en el diálogo de detalle, o {@code null} si está cerrado. */
    @NonNull
    public LiveData<PrescriptionItem> detailItem() {
        return detailItem;
    }

    /** Imagen grande decodificada fuera del hilo principal para el diálogo de detalle. */
    @NonNull
    public LiveData<Bitmap> detailImage() {
        return detailImage;
    }

    /** Indica si la imagen grande del detalle está cargando en segundo plano. */
    @NonNull
    public LiveData<Boolean> detailImageLoading() {
        return detailImageLoading;
    }

    /** Evento de URI listo para lanzar la cámara sin tocar archivos en el hilo principal. */
    @NonNull
    public LiveData<Event<Uri>> cameraLaunchRequests() {
        return cameraLaunchRequests;
    }

    /** Eventos de mensajes para mostrar en un Snackbar. */
    @NonNull
    public LiveData<Event<Integer>> messages() {
        return messages;
    }

    /** Prepara un archivo temporal en caché fuera del hilo principal y emite su URI de cámara. */
    public void requestCameraCapture() {
        if (isBusy() || !preparingCamera.compareAndSet(false, true)) {
            return;
        }
        importExecutor.execute(() -> {
            try {
                if (cleared.get()) {
                    return;
                }
                deletePendingCameraFile();
                File file = images.newCameraFile();
                pendingCameraFile = file;
                Uri uri = images.cameraUri(file);
                cameraLaunchRequests.postValue(new Event<>(uri));
            } catch (RuntimeException e) {
                deletePendingCameraFile();
                messages.postValue(new Event<>(R.string.rx_no_camera_app));
            } finally {
                preparingCamera.set(false);
            }
        });
    }

    /** Procesa el resultado de {@code TakePicture} importando o limpiando el archivo temporal. */
    public void onCameraCaptureResult(boolean captured) {
        File file = pendingCameraFile;
        pendingCameraFile = null;
        if (file == null) {
            return;
        }
        if (!captured) {
            importExecutor.execute(() -> deleteFileQuietly(file));
            return;
        }
        startImport(Uri.fromFile(file), file);
    }

    /** Cancela el archivo temporal de cámara si no se pudo lanzar la actividad externa. */
    public void cancelPendingCamera() {
        importExecutor.execute(this::deletePendingCameraFile);
    }

    /** Importa una imagen seleccionada desde la galería o el selector de fotos. */
    public void importFromUri(@NonNull Uri uri) {
        Objects.requireNonNull(uri, "uri requerida");
        if (isBusy()) {
            return;
        }
        startImport(uri, null);
    }

    @NonNull
    public String getDraftTitle() {
        return draftTitle;
    }

    public void setDraftTitle(@Nullable String title) {
        this.draftTitle = title == null ? "" : title;
    }

    @NonNull
    public String getDraftNotes() {
        return draftNotes;
    }

    public void setDraftNotes(@Nullable String notes) {
        this.draftNotes = notes == null ? "" : notes;
    }

    public boolean isDraftConsent() {
        return draftConsent;
    }

    public void setDraftConsent(boolean accepted) {
        this.draftConsent = accepted;
    }

    /** Indica si la fórmula pendiente cumple título no vacío, consentimiento y no está guardando. */
    public boolean canSavePending() {
        return pendingImport.getValue() != null
                && !draftTitle.trim().isEmpty()
                && draftConsent
                && !Boolean.TRUE.equals(saving.getValue());
    }

    /** Guarda en el repositorio la fórmula pendiente con su título, notas y consentimiento. */
    public void savePendingPrescription() {
        PendingImport pending = pendingImport.getValue();
        String cleanTitle = draftTitle.trim();
        if (pending == null || cleanTitle.isEmpty() || !draftConsent || Boolean.TRUE.equals(saving.getValue())) {
            return;
        }
        saving.setValue(true);
        repository.addPrescription(cleanTitle, pending.getImagePath(), draftNotes, new Callback<Prescription>() {
            @Override
            public void onSuccess(Prescription value) {
                saving.setValue(false);
                pendingImport.setValue(null);
                resetDraft();
                messages.setValue(new Event<>(R.string.rx_saved));
            }

            @Override
            public void onError(int message) {
                saving.setValue(false);
                messages.setValue(new Event<>(message));
            }
        });
    }

    /** Cancela el guardado pendiente y elimina la copia local importada fuera del hilo principal. */
    public void cancelPendingImport() {
        if (Boolean.TRUE.equals(saving.getValue())) {
            return;
        }
        PendingImport pending = pendingImport.getValue();
        pendingImport.setValue(null);
        resetDraft();
        if (pending != null) {
            importExecutor.execute(() -> images.delete(pending.getImagePath()));
        }
    }

    /** Abre el detalle de la fórmula seleccionada y solicita su imagen si es archivo local. */
    public void openDetail(long prescriptionId) {
        selectedDetailId.setValue(prescriptionId);
    }

    /** Cierra el diálogo de detalle y limpia su estado visual. */
    public void closeDetail() {
        selectedDetailId.setValue(null);
        detailImagePath = null;
        detailImage.setValue(null);
        detailImageLoading.setValue(false);
    }

    /** Elimina una fórmula disponible mediante el repositorio y emite el resultado. */
    public void deletePrescription(long prescriptionId) {
        repository.deletePrescription(prescriptionId, new Callback<Void>() {
            @Override
            public void onSuccess(Void value) {
                if (Objects.equals(selectedDetailId.getValue(), prescriptionId)) {
                    closeDetail();
                }
                messages.setValue(new Event<>(R.string.rx_deleted));
            }

            @Override
            public void onError(int message) {
                messages.setValue(new Event<>(message));
            }
        });
    }

    @Override
    protected void onCleared() {
        cleared.set(true);
        if (!Boolean.TRUE.equals(saving.getValue())) {
            PendingImport pending = pendingImport.getValue();
            if (pending != null) {
                images.delete(pending.getImagePath());
            }
        }
        deletePendingCameraFile();
        if (ownsImportExecutor) {
            importExecutor.shutdownNow();
        }
    }

    private void startImport(@NonNull Uri source, @Nullable File tempCameraFile) {
        PendingImport previous = pendingImport.getValue();
        if (previous != null) {
            pendingImport.setValue(null);
            importExecutor.execute(() -> images.delete(previous.getImagePath()));
        }
        resetDraft();
        importing.setValue(true);

        importExecutor.execute(() -> {
            String importedPath = null;
            try {
                if (tempCameraFile != null && (!tempCameraFile.isFile() || tempCameraFile.length() == 0L)) {
                    throw new IOException("El archivo temporal de cámara está vacío");
                }
                importedPath = images.importImage(source);
                if (cleared.get()) {
                    images.delete(importedPath);
                    return;
                }
                Bitmap preview = images.loadThumbnail(importedPath, CONSENT_PREVIEW_MAX_SIDE_PX);
                importing.postValue(false);
                pendingImport.postValue(new PendingImport(importedPath, preview));
            } catch (IOException | RuntimeException e) {
                if (importedPath != null) {
                    images.delete(importedPath);
                }
                importing.postValue(false);
                messages.postValue(new Event<>(R.string.rx_image_load_error));
            } finally {
                deleteFileQuietly(tempCameraFile);
            }
        });
    }

    private void recomputeItems() {
        if (latestPrescriptions == null || latestOrders == null) {
            return;
        }
        Map<Long, Order> ordersById = new HashMap<>(latestOrders.size());
        for (Order order : latestOrders) {
            ordersById.put(order.getId(), order);
        }
        long now = clock.getAsLong();
        List<PrescriptionItem> result = new ArrayList<>(latestPrescriptions.size());
        for (Prescription prescription : latestPrescriptions) {
            Long orderId = prescription.getOrderId();
            OrderStage stage = null;
            if (orderId != null) {
                Order order = ordersById.get(orderId);
                if (order != null) {
                    stage = OrderStatusSimulator.stageAt(order.getCreatedAt(), now);
                }
            }
            PrescriptionState state = PrescriptionState.of(orderId, stage);
            result.add(new PrescriptionItem(prescription, state, orderId));
        }
        items.setValue(Collections.unmodifiableList(result));
    }

    private void updateDetailItem() {
        Long id = selectedDetailId.getValue();
        List<PrescriptionItem> list = items.getValue();
        if (id == null || list == null) {
            detailItem.setValue(null);
            detailImagePath = null;
            detailImage.setValue(null);
            detailImageLoading.setValue(false);
            return;
        }
        PrescriptionItem match = null;
        for (PrescriptionItem item : list) {
            if (item.getId() == id) {
                match = item;
                break;
            }
        }
        detailItem.setValue(match);
        if (match == null) {
            detailImagePath = null;
            detailImage.setValue(null);
            detailImageLoading.setValue(false);
            return;
        }
        loadDetailImageIfNeeded(match.getPrescription().getImagePath());
    }

    private void loadDetailImageIfNeeded(@Nullable String imagePath) {
        if (imagePath == null || !imagePath.startsWith("/")) {
            detailImagePath = null;
            detailImage.setValue(null);
            detailImageLoading.setValue(false);
            return;
        }
        if (imagePath.equals(detailImagePath)
                && (detailImage.getValue() != null || Boolean.TRUE.equals(detailImageLoading.getValue()))) {
            return;
        }
        detailImagePath = imagePath;
        detailImage.setValue(null);
        detailImageLoading.setValue(true);
        importExecutor.execute(() -> {
            Bitmap bitmap = images.loadThumbnail(imagePath, DETAIL_PREVIEW_MAX_SIDE_PX);
            if (!imagePath.equals(detailImagePath) || cleared.get()) {
                if (bitmap != null && !bitmap.isRecycled()) {
                    bitmap.recycle();
                }
                return;
            }
            detailImageLoading.postValue(false);
            detailImage.postValue(bitmap);
        });
    }

    private boolean isBusy() {
        return Boolean.TRUE.equals(importing.getValue()) || Boolean.TRUE.equals(saving.getValue());
    }

    private void resetDraft() {
        draftTitle = "";
        draftNotes = "";
        draftConsent = false;
    }

    private void deletePendingCameraFile() {
        File file = pendingCameraFile;
        pendingCameraFile = null;
        deleteFileQuietly(file);
    }

    private static void deleteFileQuietly(@Nullable File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }

    /** Imagen importada localmente en espera de título y aceptación de consentimiento. */
    public static final class PendingImport {

        private final String imagePath;
        @Nullable
        private final Bitmap preview;

        public PendingImport(@NonNull String imagePath, @Nullable Bitmap preview) {
            this.imagePath = Objects.requireNonNull(imagePath, "imagePath requerido");
            this.preview = preview;
        }

        @NonNull
        public String getImagePath() {
            return imagePath;
        }

        @Nullable
        public Bitmap getPreview() {
            return preview;
        }
    }
}
