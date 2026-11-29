package com.syaepuddin.framejs.ui.settings;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.syaepuddin.framejs.data.local.PresetEntity;
import com.syaepuddin.framejs.databinding.ItemPresetBinding;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adapter RecyclerView untuk daftar preset video tersimpan.
 */
public class PresetAdapter extends RecyclerView.Adapter<PresetAdapter.PresetViewHolder> {

    private final List<PresetEntity> presetList = new ArrayList<>();
    private OnPresetClickListener clickListener;

    public interface OnPresetClickListener {
        void onPresetSelect(PresetEntity preset);
        void onPresetDelete(PresetEntity preset);
    }

    public void setOnPresetClickListener(OnPresetClickListener listener) {
        this.clickListener = listener;
    }

    public void setPresets(List<PresetEntity> presets) {
        presetList.clear();
        if (presets != null) {
            presetList.addAll(presets);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PresetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPresetBinding binding = ItemPresetBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new PresetViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PresetViewHolder holder, int position) {
        PresetEntity item = presetList.get(position);
        holder.binding.txtPresetName.setText(item.name);

        String details = String.format(Locale.getDefault(),
                "%dx%d, %d FPS, %.1f Mbps, %s",
                item.width, item.height, item.fps, item.bitrateMbps, item.codec
        );
        holder.binding.txtPresetDetails.setText(details);

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onPresetSelect(item);
        });

        holder.binding.btnDeletePreset.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onPresetDelete(item);
        });

        com.syaepuddin.framejs.ui.common.GlassHelper.attachPressAnimation(
                holder.itemView, holder.binding.btnDeletePreset
        );
    }

    @Override
    public int getItemCount() {
        return presetList.size();
    }

    static class PresetViewHolder extends RecyclerView.ViewHolder {
        final ItemPresetBinding binding;
        PresetViewHolder(ItemPresetBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
