package dev.yoner.boticaria.ui.catalog;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Product;
import dev.yoner.boticaria.databinding.ItemProductBinding;
import dev.yoner.boticaria.domain.Money;

import java.util.ArrayList;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    private List<Product> products = new ArrayList<>();
    private final OnProductClickListener listener;

    public interface OnProductClickListener {
        void onAddToCart(Product product);
    }

    public ProductAdapter(OnProductClickListener listener) {
        this.listener = listener;
    }

    public void setProducts(List<Product> products) {
        this.products = products;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemProductBinding binding = ItemProductBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = products.get(position);
        holder.bind(product, listener);
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemProductBinding binding;

        public ViewHolder(ItemProductBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Product product, OnProductClickListener listener) {
            binding.txtProductName.setText(product.getName());
            binding.txtCategory.setText(formatCategory(product.getCategory()));
            binding.txtProductPrice.setText(Money.format(product.getPrice()));

            // Asignar imagen
            Context context = binding.getRoot().getContext();
            binding.imgProduct.setImageResource(getProductDrawable(context, product.getImageName()));

            // Mostrar badge si requiere receta médica
            if (product.isRequiresPrescription()) {
                binding.badgePrescription.setVisibility(View.VISIBLE);
            } else {
                binding.badgePrescription.setVisibility(View.GONE);
            }

            // Click Agregar
            binding.btnAddToCart.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAddToCart(product);
                }
            });
        }

        private static String formatCategory(String category) {
            if (Product.CATEGORY_MEDICINES.equals(category)) return "Medicamentos";
            if (Product.CATEGORY_PERSONAL_CARE.equals(category)) return "Cuidado personal";
            if (Product.CATEGORY_BABY.equals(category)) return "Bebés";
            if (Product.CATEGORY_WELLNESS.equals(category)) return "Bienestar";
            return category != null ? category : "";
        }

        private int getProductDrawable(Context context, String imageName) {
            if (imageName == null || imageName.isEmpty()) return R.drawable.ic_medicine;
            int resId = context.getResources().getIdentifier(imageName, "drawable", context.getPackageName());
            return resId != 0 ? resId : R.drawable.ic_medicine;
        }
    }
}
