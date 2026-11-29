package com.syaepuddin.framejs.ui.editor;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.syaepuddin.framejs.R;
import com.syaepuddin.framejs.data.model.SampleTemplates;
import com.syaepuddin.framejs.data.model.VideoSettings;
import com.syaepuddin.framejs.databinding.DialogTemplatesSheetBinding;
import com.syaepuddin.framejs.databinding.FragmentEditorBinding;
import com.syaepuddin.framejs.engine.DeterministicClockInjector;
import com.syaepuddin.framejs.engine.RenderService;
import com.syaepuddin.framejs.ui.SharedSettingsViewModel;
import com.syaepuddin.framejs.ui.common.GlassHelper;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Fragment Editor Kode JavaScript bergaya Liquid Glass dengan live preview dan fitur impor.
 */
public class EditorFragment extends Fragment {

    private FragmentEditorBinding binding;
    private SharedSettingsViewModel sharedViewModel;

    private final ActivityResultLauncher<String> importJsFileLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onFileImported);

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentEditorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedSettingsViewModel.class);

        setupGlassSurfaces();
        setupWebViewPreview();
        setupListeners();
        observeViewModel();
    }

    private void setupGlassSurfaces() {
        GlassHelper.clipRounded(binding.codeContainer, 20f);
        GlassHelper.clipRounded(binding.previewContainer, 20f);
        GlassHelper.clipRounded(binding.previewWebview, 18f);

        GlassHelper.attachPressAnimation(
                binding.btnUndo,
                binding.btnRedo,
                binding.btnTemplate,
                binding.btnImport,
                binding.btnStartRender
        );
    }

    private void setupWebViewPreview() {
        binding.previewWebview.setBackgroundColor(Color.TRANSPARENT);
        WebSettings settings = binding.previewWebview.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
    }

    private void setupListeners() {
        binding.btnUndo.setOnClickListener(v -> binding.codeEditor.undo());
        binding.btnRedo.setOnClickListener(v -> binding.codeEditor.redo());

        binding.btnTemplate.setOnClickListener(v -> showTemplateBottomSheet());
        binding.btnImport.setOnClickListener(v -> importJsFileLauncher.launch("*/*"));

        binding.codeEditor.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String code = s.toString();
                sharedViewModel.updateJsCode(code);
                updateLivePreview(code);
            }
        });

        binding.btnStartRender.setOnClickListener(v -> startRenderingProcess());
    }

    private void observeViewModel() {
        sharedViewModel.getJsCodeLiveData().observe(getViewLifecycleOwner(), code -> {
            if (binding.codeEditor.getText() != null && !binding.codeEditor.getText().toString().equals(code)) {
                binding.codeEditor.setText(code);
            }
        });

        sharedViewModel.getVideoSettingsLiveData().observe(getViewLifecycleOwner(), settings -> {
            String currentCode = sharedViewModel.getJsCodeLiveData().getValue();
            updateLivePreview(currentCode != null ? currentCode : "");
        });
    }

    private void showTemplateBottomSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ThemeOverlay_FrameJS_BottomSheetDialog);
        DialogTemplatesSheetBinding sheetBinding = DialogTemplatesSheetBinding.inflate(getLayoutInflater());
        dialog.setContentView(sheetBinding.getRoot());
        GlassHelper.applyDialogGlass(dialog);

        GlassHelper.attachPressAnimation(
                sheetBinding.optTemplateText,
                sheetBinding.optTemplateChart,
                sheetBinding.optTemplateParticles
        );

        sheetBinding.optTemplateText.setOnClickListener(v -> {
            binding.codeEditor.setText(SampleTemplates.TEXT_ANIMATION);
            dialog.dismiss();
        });

        sheetBinding.optTemplateChart.setOnClickListener(v -> {
            binding.codeEditor.setText(SampleTemplates.BAR_CHART);
            dialog.dismiss();
        });

        sheetBinding.optTemplateParticles.setOnClickListener(v -> {
            binding.codeEditor.setText(SampleTemplates.PARTICLE_SYSTEM);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void onFileImported(Uri uri) {
        if (uri == null) return;
        try (InputStream inputStream = requireContext().getContentResolver().openInputStream(uri)) {
            if (inputStream != null) {
                byte[] bytes = new byte[inputStream.available()];
                int read = inputStream.read(bytes);
                if (read > 0) {
                    String content = new String(bytes, StandardCharsets.UTF_8);
                    binding.codeEditor.setText(content);
                    Toast.makeText(requireContext(), "File JS berhasil diimpor.", Toast.LENGTH_SHORT).show();
                }
            }
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Gagal membaca file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateLivePreview(String jsCode) {
        VideoSettings settings = sharedViewModel.getVideoSettingsLiveData().getValue();
        if (settings == null) settings = new VideoSettings();

        String html = DeterministicClockInjector.wrapHtml(
                jsCode, settings.getWidth(), settings.getHeight(),
                settings.getBackgroundColor(), settings.getFps(), true
        );
        binding.previewWebview.loadDataWithBaseURL("https://localhost/", html, "text/html", "UTF-8", null);
    }

    private void startRenderingProcess() {
        String code = binding.codeEditor.getText() != null ? binding.codeEditor.getText().toString() : "";
        VideoSettings settings = sharedViewModel.getVideoSettingsLiveData().getValue();

        if (code.trim().isEmpty()) {
            Toast.makeText(requireContext(), "Kode JavaScript tidak boleh kosong.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (settings == null || !settings.isValidResolution() || !settings.isValidFps()) {
            Toast.makeText(requireContext(), getString(R.string.err_invalid_resolution), Toast.LENGTH_SHORT).show();
            return;
        }

        Intent serviceIntent = new Intent(requireContext(), RenderService.class);
        serviceIntent.setAction(RenderService.ACTION_START_RENDER);
        serviceIntent.putExtra(RenderService.EXTRA_JS_CODE, code);
        serviceIntent.putExtra(RenderService.EXTRA_SETTINGS, settings);

        requireContext().startForegroundService(serviceIntent);

        NavOptions options = GlassHelper.buildFadeSlideNavOptions(R.id.nav_editor, true, true);
        Navigation.findNavController(requireView()).navigate(R.id.nav_render, null, options);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
