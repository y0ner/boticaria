package dev.yoner.boticaria.ui.cart;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.databinding.ItemCartBinding;
import dev.yoner.boticaria.domain.CartLine;
import dev.yoner.boticaria.domain.Money;

import java.util.ArrayList;
import java.util.List;

public class CartItemAdapter extends RecyclerView.Adapter<CartItemAdapter.ViewHolder> {

    private List<CartLine> lines = new ArrayList<>();
    private final OnCartItemClickListener listener;

    public interface OnCartItemClickListener {
        void onIncrease(CartLine line);
        void onDecrease(CartLine line);
    }

    public CartItemAdapter(OnCartItemClickListener listener) {
        this.listener = listener;
    }

    public void setCartLines(List<CartLine> newLines) {
        this.lines = newLines != null ? new ArrayList<>(newLines) : new ArrayList<>();
        notifyDataSetChanged();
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
        holder.bind(lines.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return lines.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCartBinding binding;

        public ViewHolder(ItemCartBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(CartLine line, OnCartItemClickListener listener) {
            binding.txtCartItemName.setText(line.name());
            binding.txtCartItemPrice.setText(Money.format(line.lineTotal()));
            binding.txtQuantity.setText(String.valueOf(line.quantity()));

            Context context = binding.getRoot().getContext();
            binding.imgCartItem.setImageResource(getProductDrawable(context, line.imageName()));

            binding.btnIncrease.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onIncrease(line);
                }
            });

            binding.btnDecrease.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDecrease(line);
                }
            });
        }

        private int getProductDrawable(Context context, String imageName) {
            if (imageName == null || imageName.isEmpty()) {
                return R.drawable.ic_medicine;
            }
            int resId = context.getResources().getIdentifier(imageName, "drawable", context.getPackageName());
            return resId != 0 ? resId : R.drawable.ic_medicine;
        }
    }
}
