package dev.yoner.boticaria.ui.prescription;

import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import dev.yoner.boticaria.R;
import dev.yoner.boticaria.data.model.Prescription;
import dev.yoner.boticaria.databinding.ItemPrescriptionBinding;

import java.util.ArrayList;
import java.util.List;

public class PrescriptionAdapter extends RecyclerView.Adapter<PrescriptionAdapter.ViewHolder> {

    private List<Prescription> prescriptions = new ArrayList<>();
    private final OnPrescriptionClickListener listener;

    public interface OnPrescriptionClickListener {
        void onSelectPrescription(Prescription prescription);
    }

    public PrescriptionAdapter(OnPrescriptionClickListener listener) {
        this.listener = listener;
    }

    public void setPrescriptions(List<Prescription> prescriptions) {
        this.prescriptions = prescriptions;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPrescriptionBinding binding = ItemPrescriptionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Prescription prescription = prescriptions.get(position);
        holder.bind(prescription, listener);
    }

    @Override
    public int getItemCount() {
        return prescriptions.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemPrescriptionBinding binding;

        public ViewHolder(ItemPrescriptionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Prescription p, OnPrescriptionClickListener listener) {
            binding.txtPrescriptionDate.setText(p.getUploadDate());
            binding.txtPrescriptionNotes.setText(
                    p.getNotes() != null && !p.getNotes().isEmpty() ? p.getNotes() : "Sin notas adicionales"
            );
            binding.txtPrescriptionId.setText("Receta #" + p.getId());

            // Cargar imagen real si la URL/path es un Uri válido
            String imageUrl = p.getImageUrl();
            boolean imageLoaded = false;
            if (imageUrl != null && !imageUrl.isEmpty()
                    && !imageUrl.startsWith("camera_")
                    && !imageUrl.startsWith("gallery_")) {
                try {
                    Uri uri = Uri.parse(imageUrl);
                    binding.imgPrescriptionThumb.setImageURI(uri);
                    // Verificar si la imagen se cargó correctamente
                    if (binding.imgPrescriptionThumb.getDrawable() != null) {
                        binding.imgPrescriptionFallback.setVisibility(View.GONE);
                        imageLoaded = true;
                    }
                } catch (Exception e) {
                    // Si falla, mostrar fallback
                }
            }

            if (!imageLoaded) {
                binding.imgPrescriptionThumb.setImageDrawable(null);
                binding.imgPrescriptionFallback.setVisibility(View.VISIBLE);
            }

            // Badge de estado
            binding.txtPrescriptionStatus.setText(p.getStatus());
            if ("Aprobada".equalsIgnoreCase(p.getStatus())) {
                binding.txtPrescriptionStatus.setBackgroundResource(R.drawable.bg_badge_online);
                binding.txtPrescriptionStatus.setTextColor(Color.parseColor("#388E3C"));
                binding.txtPrescriptionStatus.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
            } else if ("Pendiente".equalsIgnoreCase(p.getStatus()) || "Subida".equalsIgnoreCase(p.getStatus())) {
                binding.txtPrescriptionStatus.setBackgroundResource(R.drawable.bg_badge_offline);
                binding.txtPrescriptionStatus.setTextColor(Color.parseColor("#F57C00"));
                binding.txtPrescriptionStatus.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
            } else {
                binding.txtPrescriptionStatus.setBackgroundResource(R.drawable.bg_badge_offline);
                binding.txtPrescriptionStatus.setTextColor(Color.parseColor("#D32F2F"));
                binding.txtPrescriptionStatus.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Color.parseColor("#FFEBEE")));
            }

            // Click para asociar a la compra
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSelectPrescription(p);
                }
            });
        }
    }
}
