package com.syaepuddin.framejs.ui.results;

import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.syaepuddin.framejs.data.local.RenderHistoryEntity;
import com.syaepuddin.framejs.databinding.ItemVideoResultBinding;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Adapter RecyclerView untuk daftar video hasil rendering yang disimpan.
 */
public class VideoResultsAdapter extends RecyclerView.Adapter<VideoResultsAdapter.ResultViewHolder> {

    private final List<RenderHistoryEntity> historyList = new ArrayList<>();
    private OnResultItemClickListener listener;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface OnResultItemClickListener {
        void onPlay(RenderHistoryEntity item);
        void onShare(RenderHistoryEntity item);
        void onDelete(RenderHistoryEntity item);
    }

    public void setOnResultItemClickListener(OnResultItemClickListener listener) {
        this.listener = listener;
    }

    public void setHistoryList(List<RenderHistoryEntity> list) {
        historyList.clear();
        if (list != null) {
            historyList.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ResultViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemVideoResultBinding binding = ItemVideoResultBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ResultViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ResultViewHolder holder, int position) {
        RenderHistoryEntity item = historyList.get(position);

        holder.binding.txtTitle.setText(item.title);

        String specs = String.format(Locale.getDefault(), "%dx%d | %d FPS | %.1f Mbps",
                item.width, item.height, item.fps, item.bitrateMbps);
        holder.binding.txtSpecs.setText(specs);

        double sizeMb = item.fileSizeBytes / (1024.0 * 1024.0);
        String sizeDur = String.format(Locale.getDefault(), "%.1f MB | %d Detik", sizeMb, item.durationSec);
        holder.binding.txtSizeDuration.setText(sizeDur);

        // Load thumbnail di background thread
        executor.execute(() -> {
            Bitmap thumb = null;
            try {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                if (item.uriString != null && !item.uriString.isEmpty()) {
                    retriever.setDataSource(holder.itemView.getContext(), Uri.parse(item.uriString));
                } else if (item.filePath != null) {
                    retriever.setDataSource(item.filePath);
                }
                thumb = retriever.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                retriever.release();
            } catch (Exception ignored) {}

            Bitmap finalThumb = thumb;
            mainHandler.post(() -> {
                if (finalThumb != null) {
                    holder.binding.imgThumbnail.setImageBitmap(finalThumb);
                }
            });
        });

        holder.binding.btnPlay.setOnClickListener(v -> {
            if (listener != null) listener.onPlay(item);
        });

        holder.binding.btnShare.setOnClickListener(v -> {
            if (listener != null) listener.onShare(item);
        });

        holder.binding.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(item);
        });

        com.syaepuddin.framejs.ui.common.GlassHelper.attachPressAnimation(
                holder.binding.btnPlay,
                holder.binding.btnShare,
                holder.binding.btnDelete
        );
    }

    @Override
    public int getItemCount() {
        return historyList.size();
    }

    static class ResultViewHolder extends RecyclerView.ViewHolder {
        final ItemVideoResultBinding binding;
        ResultViewHolder(ItemVideoResultBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
