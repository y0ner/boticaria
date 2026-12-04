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

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
            binding.txtCategory.setText(product.getCategory());

            // Formato de moneda COP
            NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));
            format.setMaximumFractionDigits(0);
            binding.txtProductPrice.setText(format.format(product.getPrice()));

            // Asignar imagen
            Context context = binding.getRoot().getContext();
            binding.imgProduct.setImageResource(getProductDrawable(context, product.getImageUrl()));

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

        private int getProductDrawable(Context context, String imageName) {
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
