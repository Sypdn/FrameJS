package com.syaepuddin.framejs.ui.render;

import android.content.Intent;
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
import com.syaepuddin.framejs.R;
import com.syaepuddin.framejs.databinding.FragmentRenderBinding;
import com.syaepuddin.framejs.engine.RenderProgress;
import com.syaepuddin.framejs.engine.RenderService;
import com.syaepuddin.framejs.ui.common.GlassHelper;
import java.util.Locale;

/**
 * Fragment yang menampilkan progres rendering real-time, estimasi sisa waktu, dan pratinjau frame terbaru.
 */
public class RenderFragment extends Fragment {

    private FragmentRenderBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentRenderBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        GlassHelper.clipRounded(binding.renderPreviewContainer, 20f);
        GlassHelper.clipRounded(binding.imgFramePreview, 18f);
        GlassHelper.attachPressAnimation(binding.btnCancelRender);

        binding.btnCancelRender.setOnClickListener(v -> cancelRender());
        observeRenderProgress();
    }

    private void observeRenderProgress() {
        RenderService.getProgressLiveData().observe(getViewLifecycleOwner(), this::updateProgressUI);
    }

    private void updateProgressUI(RenderProgress progress) {
        if (progress == null || binding == null) return;

        RenderProgress.Status status = progress.getStatus();

        switch (status) {
            case IDLE:
                binding.layoutRenderIdle.setVisibility(View.VISIBLE);
                binding.layoutRenderLoading.setVisibility(View.GONE);
                binding.layoutRenderError.setVisibility(View.GONE);
                binding.imgFramePreview.setVisibility(View.GONE);

                binding.txtRenderStatus.setText(R.string.render_status_idle);
                binding.progressIndicator.setIndeterminate(false);
                binding.progressIndicator.setProgress(0);
                binding.btnCancelRender.setEnabled(false);
                binding.btnCancelRender.setAlpha(0.5f);
                break;

            case PREPARING:
                binding.layoutRenderIdle.setVisibility(View.GONE);
                binding.layoutRenderLoading.setVisibility(View.VISIBLE);
                binding.layoutRenderError.setVisibility(View.GONE);
                binding.imgFramePreview.setVisibility(View.GONE);

                binding.txtRenderStatus.setText(R.string.render_loading_hint);
                binding.progressIndicator.setIndeterminate(true);
                binding.btnCancelRender.setEnabled(true);
                binding.btnCancelRender.setAlpha(1.0f);
                break;

            case RUNNING:
                binding.layoutRenderIdle.setVisibility(View.GONE);
                binding.layoutRenderLoading.setVisibility(View.GONE);
                binding.layoutRenderError.setVisibility(View.GONE);
                binding.imgFramePreview.setVisibility(View.VISIBLE);

                binding.txtRenderStatus.setText(R.string.render_status_running);
                binding.progressIndicator.setIndeterminate(false);
                binding.progressIndicator.setProgress(progress.getPercentage());
                binding.btnCancelRender.setEnabled(true);
                binding.btnCancelRender.setAlpha(1.0f);

                String progressStr = String.format(
                        Locale.getDefault(), "Frame %d dari %d (%d%%)",
                        progress.getCurrentFrame(), progress.getTotalFrames(), progress.getPercentage()
                );
                binding.txtFrameProgress.setText(progressStr);

                long remainingSec = progress.getRemainingTimeMs() / 1000;
                long min = remainingSec / 60;
                long sec = remainingSec % 60;
                binding.txtRemainingTime.setText(String.format(Locale.getDefault(), "Sisa waktu: %02d:%02d", min, sec));

                if (progress.getLastFrameBitmap() != null && !progress.getLastFrameBitmap().isRecycled()) {
                    binding.imgFramePreview.setImageBitmap(progress.getLastFrameBitmap());
                }
                break;

            case COMPLETED:
                binding.layoutRenderIdle.setVisibility(View.GONE);
                binding.layoutRenderLoading.setVisibility(View.GONE);
                binding.layoutRenderError.setVisibility(View.GONE);
                binding.imgFramePreview.setVisibility(View.VISIBLE);

                binding.txtRenderStatus.setText(R.string.render_status_completed);
                binding.progressIndicator.setIndeterminate(false);
                binding.progressIndicator.setProgress(100);
                binding.btnCancelRender.setEnabled(false);
                binding.btnCancelRender.setAlpha(0.5f);
                binding.txtRemainingTime.setText("Selesai!");

                Toast.makeText(requireContext(), "Rendering selesai! Hasil disimpan di Movies/JS2Video.", Toast.LENGTH_LONG).show();
                NavOptions options = GlassHelper.buildFadeSlideNavOptions(R.id.nav_editor, true, true);
                Navigation.findNavController(requireView()).navigate(R.id.nav_results, null, options);
                break;

            case CANCELLED:
                binding.layoutRenderIdle.setVisibility(View.VISIBLE);
                binding.layoutRenderLoading.setVisibility(View.GONE);
                binding.layoutRenderError.setVisibility(View.GONE);
                binding.imgFramePreview.setVisibility(View.GONE);

                binding.txtRenderStatus.setText(R.string.msg_render_cancelled);
                binding.progressIndicator.setIndeterminate(false);
                binding.progressIndicator.setProgress(0);
                binding.btnCancelRender.setEnabled(false);
                binding.btnCancelRender.setAlpha(0.5f);
                break;

            case ERROR:
                String err = progress.getErrorMessage() != null ? progress.getErrorMessage() : "Terjadi kesalahan tidak diketahui.";
                binding.layoutRenderIdle.setVisibility(View.GONE);
                binding.layoutRenderLoading.setVisibility(View.GONE);
                binding.layoutRenderError.setVisibility(View.VISIBLE);
                binding.imgFramePreview.setVisibility(View.GONE);
                binding.txtRenderErrorDetail.setText(err);

                binding.txtRenderStatus.setText(String.format(getString(R.string.render_status_error), err));
                binding.progressIndicator.setIndeterminate(false);
                binding.btnCancelRender.setEnabled(false);
                binding.btnCancelRender.setAlpha(0.5f);
                break;
        }
    }

    private void cancelRender() {
        Intent serviceIntent = new Intent(requireContext(), RenderService.class);
        serviceIntent.setAction(RenderService.ACTION_CANCEL_RENDER);
        requireContext().startService(serviceIntent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
