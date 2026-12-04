package dev.yoner.boticaria.ui.cart;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.databinding.ItemCartBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CartItemAdapter extends RecyclerView.Adapter<CartItemAdapter.ViewHolder> {

    private List<Product> products = new ArrayList<>();
    private List<Integer> quantities = new ArrayList<>();
    private final OnCartItemClickListener listener;

    public interface OnCartItemClickListener {
        void onIncrease(Product product);
        void onDecrease(Product product);
    }

    public CartItemAdapter(OnCartItemClickListener listener) {
        this.listener = listener;
    }

    public void setCartData(Map<Product, Integer> cartMap) {
        products.clear();
        quantities.clear();
        if (cartMap != null) {
            for (Map.Entry<Product, Integer> entry : cartMap.entrySet()) {
                products.add(entry.getKey());
                quantities.add(entry.getValue());
            }
        }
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
        Product product = products.get(position);
        int quantity = quantities.get(position);
        holder.bind(product, quantity, listener);
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCartBinding binding;

        public ViewHolder(ItemCartBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Product product, int quantity, OnCartItemClickListener listener) {
            binding.txtCartItemName.setText(product.getName());

            // Formato de moneda
            NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));
            format.setMaximumFractionDigits(0);
            binding.txtCartItemPrice.setText(format.format(product.getPrice() * quantity));

            binding.txtQuantity.setText(String.valueOf(quantity));
            android.content.Context context = binding.getRoot().getContext();
            binding.imgCartItem.setImageResource(getProductDrawable(context, product.getImageUrl()));

            // Callbacks
            binding.btnIncrease.setOnClickListener(v -> {
                if (listener != null) listener.onIncrease(product);
            });

            binding.btnDecrease.setOnClickListener(v -> {
                if (listener != null) listener.onDecrease(product);
            });
        }

        private int getProductDrawable(android.content.Context context, String imageName) {
            if (imageName == null) return R.drawable.ic_medicine;
            
            // Buscar dinámicamente por nombre de recurso si existe en la carpeta drawable
            int resId = context.getResources().getIdentifier(imageName, "drawable", context.getPackageName());
            if (resId != 0) {
                return resId;
            }

            switch (imageName) {
                case "ic_diapers":
                case "ic_baby_milk":
                    return R.drawable.ic_baby;
                case "ic_toothpaste":
                case "ic_shampoo":
                case "ic_sunscreen":
                    return R.drawable.ic_personal_care;
                default:
                    return R.drawable.ic_medicine;
            }
        }
    }
}
