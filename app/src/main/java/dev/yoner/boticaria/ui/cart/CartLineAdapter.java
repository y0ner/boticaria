package dev.yoner.boticaria.ui.cart;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.databinding.ItemCartBinding;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.domain.Money;
import dev.yoner.boticaria.ui.common.Images;

/** Adaptador de líneas del carrito con selector de cantidad y actualización por {@link DiffUtil}. */
public class CartLineAdapter extends ListAdapter<CartLine, CartLineAdapter.ViewHolder> {

    /** Acciones de cantidad sobre una línea del carrito. */
    public interface OnCartLineActionListener {
        void onIncrease(CartLine line);
        void onDecrease(CartLine line);
    }

    private static final DiffUtil.ItemCallback<CartLine> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<CartLine>() {
                @Override
                public boolean areItemsTheSame(@NonNull CartLine oldItem, @NonNull CartLine newItem) {
                    return oldItem.productId() == newItem.productId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull CartLine oldItem, @NonNull CartLine newItem) {
                    return oldItem.equals(newItem);
                }
            };

    private final OnCartLineActionListener listener;

    public CartLineAdapter(@NonNull OnCartLineActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCartBinding binding = ItemCartBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    /** Vista de una línea individual del carrito. */
    public final class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCartBinding binding;

        ViewHolder(@NonNull ItemCartBinding binding) {
            super(binding.getRoot());
            this.binding = binding;

            binding.btnIncrease.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onIncrease(getItem(pos));
                }
            });

            binding.btnDecrease.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onDecrease(getItem(pos));
                }
            });
        }

        void bind(@NonNull CartLine line) {
            Context context = binding.getRoot().getContext();
            int thumbRes = Images.drawableId(context, line.imageName());
            binding.imgCartItem.setImageResource(thumbRes != 0 ? thumbRes : R.drawable.ic_medicine);

            binding.txtCartItemName.setText(line.name());
            String formattedUnitPrice = Money.format(line.unitPrice());
            String formattedLineTotal = Money.format(line.lineTotal());

            binding.txtCartItemUnitPrice.setText(
                    context.getString(R.string.cart_unit_price, formattedUnitPrice));
            binding.txtCartItemPrice.setText(formattedLineTotal);
            binding.badgeRx.setVisibility(line.requiresPrescription() ? View.VISIBLE : View.GONE);
            binding.txtQuantity.setText(String.valueOf(line.quantity()));

            binding.btnDecrease.setIconResource(
                    line.quantity() <= 1 ? R.drawable.ic_delete : R.drawable.ic_remove);
            binding.btnDecrease.setContentDescription(
                    context.getString(R.string.cart_decrease_quantity, line.name()));
            binding.btnIncrease.setContentDescription(
                    context.getString(R.string.cart_increase_quantity, line.name()));

            binding.productInfoContainer.setContentDescription(
                    context.getString(
                            R.string.cart_line_cd,
                            line.name(),
                            line.quantity(),
                            formattedUnitPrice,
                            formattedLineTotal
                    ));
        }
    }
}
