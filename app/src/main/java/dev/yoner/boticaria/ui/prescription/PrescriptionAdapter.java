package dev.yoner.boticaria.ui.prescription;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.images.PrescriptionImages;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.databinding.ItemPrescriptionBinding;
import dev.yoner.boticaria.domain.PrescriptionState;
import dev.yoner.boticaria.ui.common.Dates;
import dev.yoner.boticaria.ui.common.Images;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Adaptador de la lista de fórmulas médicas con carga asíncrona de miniaturas en caché
 * {@link LruCache} y verificación de reutilización de vistas.
 */
public class PrescriptionAdapter extends ListAdapter<PrescriptionItem, PrescriptionAdapter.ViewHolder> {

    /** Oyente de selección de una fórmula de la lista. */
    public interface OnPrescriptionClickListener {
        void onPrescriptionClick(@NonNull PrescriptionItem item);
    }

    private static final DiffUtil.ItemCallback<PrescriptionItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<PrescriptionItem>() {
                @Override
                public boolean areItemsTheSame(
                        @NonNull PrescriptionItem oldItem,
                        @NonNull PrescriptionItem newItem
                ) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull PrescriptionItem oldItem,
                        @NonNull PrescriptionItem newItem
                ) {
                    return oldItem.equals(newItem);
                }
            };

    private final OnPrescriptionClickListener listener;
    private final PrescriptionImages images;
    private final ExecutorService thumbExecutor;
    private final Handler mainHandler;
    private final LruCache<String, Bitmap> thumbnailCache;

    /** Crea el adaptador con su oyente de toque y el cargador de imágenes locales. */
    public PrescriptionAdapter(
            @NonNull OnPrescriptionClickListener listener,
            @NonNull PrescriptionImages images
    ) {
        super(DIFF_CALLBACK);
        this.listener = Objects.requireNonNull(listener, "listener requerido");
        this.images = Objects.requireNonNull(images, "images requerido");
        this.thumbExecutor = Executors.newFixedThreadPool(2);
        this.mainHandler = new Handler(Looper.getMainLooper());
        int maxMemoryKb = (int) (Runtime.getRuntime().maxMemory() / 1024L);
        int cacheSizeKb = Math.max(2048, maxMemoryKb / 16);
        this.thumbnailCache = new LruCache<String, Bitmap>(cacheSizeKb) {
            @Override
            protected int sizeOf(@NonNull String key, @NonNull Bitmap value) {
                return Math.max(1, value.getByteCount() / 1024);
            }
        };
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPrescriptionBinding binding = ItemPrescriptionBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    /** Detiene el ejecutor de miniaturas y limpia la caché al destruir la vista del fragmento. */
    public void release() {
        thumbExecutor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
        thumbnailCache.evictAll();
    }

    static String resolveTitle(@NonNull Context context, @NonNull Prescription prescription) {
        String title = prescription.getTitle();
        if (title == null || title.trim().isEmpty()) {
            return context.getString(R.string.rx_title);
        }
        return title.trim();
    }

    /**
     * Aplica fondo, color de texto del tema y etiqueta localizada de estado sobre la insignia dada,
     * devolviendo el texto resultante para accesibilidad o reutilización.
     */
    @NonNull
    static String applyStateBadge(@NonNull TextView badgeView, @NonNull PrescriptionItem item) {
        Context context = badgeView.getContext();
        PrescriptionState state = item.getState();
        String label;
        int backgroundRes;
        int textColor;

        if (state == PrescriptionState.AVAILABLE) {
            label = context.getString(R.string.rx_state_available);
            backgroundRes = R.drawable.bg_badge_success;
            textColor = MaterialColors.getColor(badgeView, R.attr.colorSuccess);
        } else if (state == PrescriptionState.ATTACHED && item.getOrderId() != null) {
            label = context.getString(R.string.rx_state_attached, item.getOrderId());
            backgroundRes = R.drawable.bg_badge_rx;
            textColor = MaterialColors.getColor(
                    badgeView,
                    com.google.android.material.R.attr.colorOnPrimaryContainer
            );
        } else {
            label = context.getString(R.string.rx_state_used);
            backgroundRes = R.drawable.bg_badge_neutral;
            textColor = MaterialColors.getColor(
                    badgeView,
                    com.google.android.material.R.attr.colorOnSurfaceVariant
            );
        }

        badgeView.setText(label);
        badgeView.setBackgroundResource(backgroundRes);
        badgeView.setTextColor(textColor);
        return label;
    }

    final class ViewHolder extends RecyclerView.ViewHolder {

        private final ItemPrescriptionBinding binding;

        ViewHolder(@NonNull ItemPrescriptionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull PrescriptionItem item) {
            Context context = binding.getRoot().getContext();
            Prescription prescription = item.getPrescription();

            String title = resolveTitle(context, prescription);
            String date = Dates.shortDate(context, prescription.getCreatedAt());
            String stateLabel = applyStateBadge(binding.txtPrescriptionState, item);

            binding.txtPrescriptionTitle.setText(title);
            binding.txtPrescriptionDate.setText(date);
            binding.getRoot().setContentDescription(
                    context.getString(R.string.rx_item_cd, title, date, stateLabel)
            );
            binding.getRoot().setOnClickListener(v -> listener.onPrescriptionClick(item));

            bindThumbnail(context, prescription.getImagePath());
        }

        private void bindThumbnail(@NonNull Context context, @Nullable String imagePath) {
            int drawableRes = Images.drawableId(context, imagePath);
            if (drawableRes != 0) {
                binding.imgPrescriptionThumb.setTag(null);
                binding.imgPrescriptionThumb.setScaleType(ImageView.ScaleType.FIT_CENTER);
                binding.imgPrescriptionThumb.setImageResource(drawableRes);
                binding.imgPrescriptionFallback.setVisibility(View.GONE);
                return;
            }

            if (imagePath == null || !imagePath.startsWith("/")) {
                showFallback();
                return;
            }

            binding.imgPrescriptionThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Bitmap cached = thumbnailCache.get(imagePath);
            if (cached != null && !cached.isRecycled()) {
                binding.imgPrescriptionThumb.setTag(imagePath);
                binding.imgPrescriptionThumb.setImageBitmap(cached);
                binding.imgPrescriptionFallback.setVisibility(View.GONE);
                return;
            }

            showFallback();
            binding.imgPrescriptionThumb.setTag(imagePath);
            if (thumbExecutor.isShutdown()) {
                return;
            }

            int thumbSizePx = Math.max(
                    context.getResources().getDimensionPixelSize(R.dimen.thumb_list),
                    112
            );
            thumbExecutor.execute(() -> {
                Bitmap loaded = images.loadThumbnail(imagePath, thumbSizePx);
                if (loaded != null) {
                    thumbnailCache.put(imagePath, loaded);
                }
                mainHandler.post(() -> {
                    if (!imagePath.equals(binding.imgPrescriptionThumb.getTag())) {
                        return;
                    }
                    if (loaded != null && !loaded.isRecycled()) {
                        binding.imgPrescriptionThumb.setImageBitmap(loaded);
                        binding.imgPrescriptionFallback.setVisibility(View.GONE);
                    } else {
                        binding.imgPrescriptionThumb.setImageDrawable(null);
                        binding.imgPrescriptionFallback.setVisibility(View.VISIBLE);
                    }
                });
            });
        }

        private void showFallback() {
            binding.imgPrescriptionThumb.setTag(null);
            binding.imgPrescriptionThumb.setImageDrawable(null);
            binding.imgPrescriptionFallback.setVisibility(View.VISIBLE);
        }
    }
}
