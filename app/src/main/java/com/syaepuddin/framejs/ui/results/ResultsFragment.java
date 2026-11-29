package com.syaepuddin.framejs.ui.results;

import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.syaepuddin.framejs.R;
import com.syaepuddin.framejs.data.local.AppDatabase;
import com.syaepuddin.framejs.data.local.RenderHistoryEntity;
import com.syaepuddin.framejs.databinding.DialogGlassConfirmBinding;
import com.syaepuddin.framejs.databinding.FragmentResultsBinding;
import com.syaepuddin.framejs.ui.common.GlassHelper;
import java.io.File;

/**
 * Fragment yang menampilkan daftar video hasil rendering yang tersimpan.
 */
public class ResultsFragment extends Fragment {

    private FragmentResultsBinding binding;
    private VideoResultsAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentResultsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerView();
        observeHistory();

        GlassHelper.attachPressAnimation(binding.btnGoToEditor);
        binding.btnGoToEditor.setOnClickListener(v -> {
            NavOptions options = GlassHelper.buildFadeSlideNavOptions(R.id.nav_editor, true, true);
            Navigation.findNavController(requireView()).navigate(R.id.nav_editor, null, options);
        });
    }

    private void setupRecyclerView() {
        adapter = new VideoResultsAdapter();
        binding.rvResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvResults.setAdapter(adapter);

        adapter.setOnResultItemClickListener(new VideoResultsAdapter.OnResultItemClickListener() {
            @Override
            public void onPlay(RenderHistoryEntity item) {
                playVideo(item);
            }

            @Override
            public void onShare(RenderHistoryEntity item) {
                shareVideo(item);
            }

            @Override
            public void onDelete(RenderHistoryEntity item) {
                showDeleteConfirmDialog(item);
            }
        });
    }

    private void observeHistory() {
        AppDatabase.getInstance(requireContext()).renderHistoryDao().getAllHistory()
                .observe(getViewLifecycleOwner(), list -> {
                    if (list == null || list.isEmpty()) {
                        binding.rvResults.setVisibility(View.GONE);
                        binding.layoutEmptyState.setVisibility(View.VISIBLE);
                    } else {
                        binding.rvResults.setVisibility(View.VISIBLE);
                        binding.layoutEmptyState.setVisibility(View.GONE);
                        adapter.setHistoryList(list);
                    }
                });
    }

    private void showDeleteConfirmDialog(RenderHistoryEntity item) {
        Dialog dialog = new Dialog(requireContext());
        DialogGlassConfirmBinding dialogBinding = DialogGlassConfirmBinding.inflate(getLayoutInflater());
        dialog.setContentView(dialogBinding.getRoot());
        GlassHelper.applyDialogGlass(dialog);

        if (dialog.getWindow() != null) {
            int margin = getResources().getDimensionPixelSize(R.dimen.space_24);
            int width = getResources().getDisplayMetrics().widthPixels - (margin * 2);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        GlassHelper.attachPressAnimation(dialogBinding.btnDialogCancel, dialogBinding.btnDialogConfirm);

        dialogBinding.btnDialogCancel.setOnClickListener(v -> dialog.dismiss());
        dialogBinding.btnDialogConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            deleteVideo(item);
        });

        dialog.show();
    }

    private void playVideo(RenderHistoryEntity item) {
        Uri videoUri = getItemUri(item);
        if (videoUri == null) {
            Toast.makeText(requireContext(), "File video tidak ditemukan.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(videoUri, "video/mp4");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Gagal memutar video: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void shareVideo(RenderHistoryEntity item) {
        Uri videoUri = getItemUri(item);
        if (videoUri == null) {
            Toast.makeText(requireContext(), "File video tidak ditemukan.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("video/mp4");
            intent.putExtra(Intent.EXTRA_STREAM, videoUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Bagikan Video FrameJS"));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Gagal membagikan video: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteVideo(RenderHistoryEntity item) {
        new Thread(() -> {
            AppDatabase.getInstance(requireContext()).renderHistoryDao().deleteHistoryById(item.id);

            if (item.uriString != null) {
                try {
                    requireContext().getContentResolver().delete(Uri.parse(item.uriString), null, null);
                } catch (Exception ignored) {}
            }

            if (item.filePath != null) {
                File f = new File(item.filePath);
                if (f.exists()) f.delete();
            }
        }).start();

        Toast.makeText(requireContext(), "Video berhasil dihapus.", Toast.LENGTH_SHORT).show();
    }

    private Uri getItemUri(RenderHistoryEntity item) {
        if (item.uriString != null && !item.uriString.isEmpty()) {
            return Uri.parse(item.uriString);
        }
        if (item.filePath != null) {
            File file = new File(item.filePath);
            if (file.exists()) {
                return Uri.fromFile(file);
            }
        }
        return null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
