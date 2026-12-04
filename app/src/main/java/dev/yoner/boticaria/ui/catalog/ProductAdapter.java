package dev.yoner.boticaria.ui.catalog;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.databinding.ItemProductBinding;
import dev.yoner.boticaria.domain.Money;
import dev.yoner.boticaria.ui.common.Images;

import java.util.Objects;

/** Adaptador de tarjetas del catálogo en rejilla con {@link DiffUtil}. */
public final class ProductAdapter extends ListAdapter<Product, ProductAdapter.ViewHolder> {

    /** Acciones al interactuar con una tarjeta o su botón de agregado rápido. */
    public interface Listener {
        void onProductClick(@NonNull Product product);

        void onAddToCartClick(@NonNull Product product);
    }

    private static final DiffUtil.ItemCallback<Product> DIFF_CALLBACK = new DiffUtil.ItemCallback<Product>() {
        @Override
        public boolean areItemsTheSame(@NonNull Product oldItem, @NonNull Product newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Product oldItem, @NonNull Product newItem) {
            return oldItem.getId() == newItem.getId()
                    && oldItem.getPrice() == newItem.getPrice()
                    && oldItem.isRequiresPrescription() == newItem.isRequiresPrescription()
                    && Objects.equals(oldItem.getName(), newItem.getName())
                    && Objects.equals(oldItem.getPresentation(), newItem.getPresentation())
                    && Objects.equals(oldItem.getActiveIngredient(), newItem.getActiveIngredient())
                    && Objects.equals(oldItem.getDescription(), newItem.getDescription())
                    && Objects.equals(oldItem.getCategory(), newItem.getCategory())
                    && Objects.equals(oldItem.getImageName(), newItem.getImageName());
        }
    };

    private final Listener listener;

    /** Crea el adaptador con el receptor de clics sobre tarjeta y botón rápido. */
    public ProductAdapter(@NonNull Listener listener) {
        super(DIFF_CALLBACK);
        this.listener = Objects.requireNonNull(listener, "listener requerido");
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemProductBinding binding = ItemProductBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    /** Aplica un ícono pequeño con tinte temático al inicio de una insignia. */
    static void applyBadgeIcon(@NonNull TextView badge,
                               @DrawableRes int iconRes,
                               @AttrRes int tintAttr) {
        Drawable raw = ContextCompat.getDrawable(badge.getContext(), iconRes);
        if (raw == null) {
            badge.setCompoundDrawablesRelative(null, null, null, null);
            return;
        }
        Drawable icon = DrawableCompat.wrap(raw).mutate();
        int size = badge.getResources().getDimensionPixelSize(R.dimen.space_md);
        icon.setBounds(0, 0, size, size);
        DrawableCompat.setTint(icon, MaterialColors.getColor(badge, tintAttr));
        badge.setCompoundDrawablesRelative(icon, null, null, null);
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemProductBinding binding;

        ViewHolder(@NonNull ItemProductBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            applyBadgeIcon(
                    binding.badgePrescription,
                    R.drawable.ic_file,
                    com.google.android.material.R.attr.colorOnPrimaryContainer
            );
        }

        void bind(@NonNull Product product, @NonNull Listener listener) {
            Context context = binding.getRoot().getContext();
            String name = product.getName() == null ? "" : product.getName();
            String categoryLabel = context.getString(CategoryLabels.labelRes(product.getCategory()));
            String formattedPrice = Money.format(product.getPrice());

            binding.txtCategory.setText(categoryLabel);
            binding.txtProductName.setText(name);
            binding.txtProductPrice.setText(formattedPrice);

            int imageRes = Images.drawableId(context, product.getImageName());
            binding.imgProduct.setImageResource(imageRes != 0 ? imageRes : R.drawable.ic_medicine);

            binding.badgePrescription.setVisibility(
                    product.isRequiresPrescription() ? View.VISIBLE : View.GONE
            );

            if (product.isRequiresPrescription()) {
                binding.cardProduct.setContentDescription(context.getString(
                        R.string.catalog_product_card_rx_cd,
                        name,
                        categoryLabel,
                        formattedPrice,
                        context.getString(R.string.detail_badge_rx)
                ));
            } else {
                binding.cardProduct.setContentDescription(context.getString(
                        R.string.catalog_product_card_cd,
                        name,
                        categoryLabel,
                        formattedPrice
                ));
            }
            binding.btnAddToCart.setContentDescription(
                    context.getString(R.string.catalog_add_to_cart_cd, name)
            );
            binding.cardProduct.setOnClickListener(v -> listener.onProductClick(product));
            binding.btnAddToCart.setOnClickListener(v -> listener.onAddToCartClick(product));
        }
    }
}
