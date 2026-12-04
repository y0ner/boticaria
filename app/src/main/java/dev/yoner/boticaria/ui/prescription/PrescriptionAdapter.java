package dev.yoner.boticaria.ui.prescription;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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
import dev.yoner.boticaria.domain.PrescriptionState;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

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
        this.prescriptions = prescriptions != null ? prescriptions : new ArrayList<>();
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
            String dateText = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    .format(new Date(p.getCreatedAt()));
            binding.txtPrescriptionDate.setText(dateText);
            binding.txtPrescriptionNotes.setText(
                    p.getNotes() != null && !p.getNotes().isEmpty() ? p.getNotes() : "Sin notas adicionales"
            );
            binding.txtPrescriptionId.setText(
                    p.getTitle() != null && !p.getTitle().isEmpty() ? p.getTitle() : ("Receta #" + p.getId())
            );

            Context context = binding.getRoot().getContext();
            String imagePath = p.getImagePath();
            boolean imageLoaded = false;
            if (imagePath != null && imagePath.startsWith("drawable:")) {
                String drawableName = imagePath.substring("drawable:".length());
                int resId = context.getResources().getIdentifier(drawableName, "drawable", context.getPackageName());
                if (resId != 0) {
                    binding.imgPrescriptionThumb.setImageResource(resId);
                    binding.imgPrescriptionFallback.setVisibility(View.GONE);
                    imageLoaded = true;
                }
            } else if (imagePath != null && imagePath.startsWith("/")) {
                File file = new File(imagePath);
                if (file.exists()) {
                    Bitmap bmp = BitmapFactory.decodeFile(imagePath);
                    if (bmp != null) {
                        binding.imgPrescriptionThumb.setImageBitmap(bmp);
                        binding.imgPrescriptionFallback.setVisibility(View.GONE);
                        imageLoaded = true;
                    }
                }
            } else if (imagePath != null && !imagePath.isEmpty()) {
                try {
                    Uri uri = Uri.parse(imagePath);
                    binding.imgPrescriptionThumb.setImageURI(uri);
                    if (binding.imgPrescriptionThumb.getDrawable() != null) {
                        binding.imgPrescriptionFallback.setVisibility(View.GONE);
                        imageLoaded = true;
                    }
                } catch (Exception ignored) {
                    imageLoaded = false;
                }
            }

            if (!imageLoaded) {
                binding.imgPrescriptionThumb.setImageDrawable(null);
                binding.imgPrescriptionFallback.setVisibility(View.VISIBLE);
            }

            PrescriptionState state = PrescriptionState.of(p.getOrderId(), null);
            if (state == PrescriptionState.AVAILABLE) {
                binding.txtPrescriptionStatus.setText("Disponible");
                binding.txtPrescriptionStatus.setBackgroundResource(R.drawable.bg_badge_online);
                binding.txtPrescriptionStatus.setTextColor(Color.parseColor("#388E3C"));
                binding.txtPrescriptionStatus.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(Color.parseColor("#E8F5E9")));
            } else {
                binding.txtPrescriptionStatus.setText("Adjunta #" + p.getOrderId());
                binding.txtPrescriptionStatus.setBackgroundResource(R.drawable.bg_badge_offline);
                binding.txtPrescriptionStatus.setTextColor(Color.parseColor("#F57C00"));
                binding.txtPrescriptionStatus.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(Color.parseColor("#FFF3E0")));
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSelectPrescription(p);
                }
            });
        }
    }
}
