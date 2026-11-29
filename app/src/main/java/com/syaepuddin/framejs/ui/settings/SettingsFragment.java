package com.syaepuddin.framejs.ui.settings;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.syaepuddin.framejs.R;
import com.syaepuddin.framejs.data.local.PresetEntity;
import com.syaepuddin.framejs.data.model.VideoSettings;
import com.syaepuddin.framejs.databinding.FragmentSettingsBinding;
import com.syaepuddin.framejs.engine.VideoEncoder;
import com.syaepuddin.framejs.ui.SharedSettingsViewModel;
import com.syaepuddin.framejs.ui.common.GlassHelper;

/**
 * Fragment Pengaturan Video dengan kontrol resolusi, rasio, FPS, bitrate, codec, audio, dan preset.
 */
public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private SharedSettingsViewModel sharedViewModel;
    private PresetAdapter presetAdapter;
    private boolean isUpdatingUI = false;

    private static final String[] RESOLUTION_OPTIONS = {"1080p (1920x1080)", "720p (1280x720)", "480p (854x480)", "1440p (2560x1440)", "4K (3840x2160)", "Kustom"};
    private static final String[] ASPECT_RATIO_OPTIONS = {"16:9", "9:16", "1:1", "4:5", "21:9", "Kustom"};

    private final ActivityResultLauncher<String> selectAudioLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onAudioSelected);

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedSettingsViewModel.class);

        setupSpinners();
        setupRecyclerView();
        setupListeners();
        setupGlassInteractions();
        observeViewModel();
    }

    private void setupGlassInteractions() {
        GlassHelper.attachPressAnimation(
                binding.btnSelectAudio,
                binding.btnClearAudio,
                binding.btnSavePreset,
                binding.btnCodecH264,
                binding.btnCodecHevc
        );
    }

    private void setupSpinners() {
        ArrayAdapter<String> resAdapter = new ArrayAdapter<>(requireContext(), R.layout.item_spinner_glass, RESOLUTION_OPTIONS);
        resAdapter.setDropDownViewResource(R.layout.item_spinner_glass);
        binding.spinnerResolution.setAdapter(resAdapter);

        ArrayAdapter<String> aspectAdapter = new ArrayAdapter<>(requireContext(), R.layout.item_spinner_glass, ASPECT_RATIO_OPTIONS);
        aspectAdapter.setDropDownViewResource(R.layout.item_spinner_glass);
        binding.spinnerAspectRatio.setAdapter(aspectAdapter);
    }

    private void setupRecyclerView() {
        presetAdapter = new PresetAdapter();
        binding.rvPresets.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPresets.setAdapter(presetAdapter);

        presetAdapter.setOnPresetClickListener(new PresetAdapter.OnPresetClickListener() {
            @Override
            public void onPresetSelect(PresetEntity preset) {
                sharedViewModel.applyPreset(preset);
                Toast.makeText(requireContext(), "Preset '" + preset.name + "' diterapkan.", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onPresetDelete(PresetEntity preset) {
                sharedViewModel.deletePreset(preset.id);
                Toast.makeText(requireContext(), "Preset dihapus.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupListeners() {
        binding.spinnerResolution.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isUpdatingUI) return;
                switch (position) {
                    case 0: setResolution(1920, 1080); break;
                    case 1: setResolution(1280, 720); break;
                    case 2: setResolution(854, 480); break;
                    case 3: setResolution(2560, 1440); break;
                    case 4: setResolution(3840, 2160); break;
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        binding.spinnerAspectRatio.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isUpdatingUI) return;
                VideoSettings s = getOrCreateSettings();
                int w = s.getWidth();
                int h;
                switch (position) {
                    case 0: h = (w * 9) / 16; break;
                    case 1: h = (w * 16) / 9; break;
                    case 2: h = w; break;
                    case 3: h = (w * 5) / 4; break;
                    case 4: h = (w * 9) / 21; break;
                    default: return;
                }
                if (h % 2 != 0) h++;
                setResolution(w, h);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        TextWatcher textWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (isUpdatingUI) return;
                applyInputsToViewModel();
            }
        };

        binding.inputWidth.addTextChangedListener(textWatcher);
        binding.inputHeight.addTextChangedListener(textWatcher);
        binding.inputFps.addTextChangedListener(textWatcher);
        binding.inputDuration.addTextChangedListener(textWatcher);
        binding.inputBgColor.addTextChangedListener(textWatcher);

        binding.switchAutoBitrate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            binding.containerManualBitrate.setVisibility(isChecked ? View.GONE : View.VISIBLE);
            if (!isUpdatingUI) applyInputsToViewModel();
        });

        binding.sliderBitrate.addOnChangeListener((slider, value, fromUser) -> {
            binding.txtBitrateVal.setText(String.format(java.util.Locale.getDefault(), "Bitrate: %.1f Mbps", value));
            if (fromUser && !isUpdatingUI) applyInputsToViewModel();
        });

        binding.toggleCodec.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked || isUpdatingUI) return;
            if (checkedId == R.id.btn_codec_hevc) {
                if (!VideoEncoder.isHevcSupported()) {
                    Toast.makeText(requireContext(), getString(R.string.err_unsupported_codec), Toast.LENGTH_LONG).show();
                    binding.toggleCodec.check(R.id.btn_codec_h264);
                    return;
                }
            }
            applyInputsToViewModel();
        });

        binding.btnSelectAudio.setOnClickListener(v -> selectAudioLauncher.launch("audio/*"));
        binding.btnClearAudio.setOnClickListener(v -> {
            VideoSettings s = getOrCreateSettings();
            s.setAudioPath(null);
            sharedViewModel.updateVideoSettings(s);
            binding.txtAudioFile.setText(R.string.label_no_audio);
        });

        binding.btnSavePreset.setOnClickListener(v -> {
            String name = binding.inputPresetName.getText() != null ? binding.inputPresetName.getText().toString() : "";
            if (name.trim().isEmpty()) {
                Toast.makeText(requireContext(), "Masukkan nama preset terlebih dahulu.", Toast.LENGTH_SHORT).show();
                return;
            }
            applyInputsToViewModel();
            sharedViewModel.savePreset(name);
            binding.inputPresetName.setText("");
            Toast.makeText(requireContext(), getString(R.string.msg_preset_saved), Toast.LENGTH_SHORT).show();
        });
    }

    private void observeViewModel() {
        sharedViewModel.getVideoSettingsLiveData().observe(getViewLifecycleOwner(), this::updateUIFromSettings);
        sharedViewModel.getAllPresetsLiveData().observe(getViewLifecycleOwner(), presets -> presetAdapter.setPresets(presets));
    }

    private void updateUIFromSettings(VideoSettings s) {
        if (s == null) return;
        isUpdatingUI = true;

        binding.inputWidth.setText(String.valueOf(s.getWidth()));
        binding.inputHeight.setText(String.valueOf(s.getHeight()));
        binding.inputFps.setText(String.valueOf(s.getFps()));
        binding.inputDuration.setText(String.valueOf(s.getDurationSec()));
        binding.inputBgColor.setText(s.getBackgroundColor());

        binding.switchAutoBitrate.setChecked(s.isAutoBitrate());
        binding.containerManualBitrate.setVisibility(s.isAutoBitrate() ? View.GONE : View.VISIBLE);
        binding.sliderBitrate.setValue(Math.max(1.0f, Math.min(s.getBitrateMbps(), 100.0f)));
        binding.txtBitrateVal.setText(String.format(java.util.Locale.getDefault(), "Bitrate: %.1f Mbps", s.getBitrateMbps()));

        if (VideoSettings.CODEC_HEVC.equalsIgnoreCase(s.getCodec())) {
            binding.toggleCodec.check(R.id.btn_codec_hevc);
        } else {
            binding.toggleCodec.check(R.id.btn_codec_h264);
        }

        if (s.getAudioPath() != null) {
            binding.txtAudioFile.setText("Audio: " + Uri.parse(s.getAudioPath()).getLastPathSegment());
        } else {
            binding.txtAudioFile.setText(R.string.label_no_audio);
        }

        binding.txtEstFileSize.setText(String.format(getString(R.string.est_file_size), s.getFormattedEstimatedFileSize()));
        binding.txtEstRenderTime.setText(String.format(getString(R.string.est_render_time), String.valueOf(s.getEstimatedRenderTimeSec())));

        isUpdatingUI = false;
    }

    private void setResolution(int w, int h) {
        binding.inputWidth.setText(String.valueOf(w));
        binding.inputHeight.setText(String.valueOf(h));
        applyInputsToViewModel();
    }

    private void applyInputsToViewModel() {
        VideoSettings s = getOrCreateSettings();

        try { s.setWidth(Integer.parseInt(binding.inputWidth.getText().toString())); } catch (Exception ignored) {}
        try { s.setHeight(Integer.parseInt(binding.inputHeight.getText().toString())); } catch (Exception ignored) {}
        try { s.setFps(Integer.parseInt(binding.inputFps.getText().toString())); } catch (Exception ignored) {}
        try { s.setDurationSec(Integer.parseInt(binding.inputDuration.getText().toString())); } catch (Exception ignored) {}

        s.setBackgroundColor(binding.inputBgColor.getText() != null ? binding.inputBgColor.getText().toString() : "#0F172A");
        s.setAutoBitrate(binding.switchAutoBitrate.isChecked());
        s.setBitrateMbps(binding.sliderBitrate.getValue());

        int checkedCodecId = binding.toggleCodec.getCheckedButtonId();
        if (checkedCodecId == R.id.btn_codec_hevc) {
            s.setCodec(VideoSettings.CODEC_HEVC);
        } else {
            s.setCodec(VideoSettings.CODEC_H264);
        }

        sharedViewModel.updateVideoSettings(s);
    }

    private VideoSettings getOrCreateSettings() {
        VideoSettings s = sharedViewModel.getVideoSettingsLiveData().getValue();
        return s != null ? s : new VideoSettings();
    }

    private void onAudioSelected(Uri uri) {
        if (uri == null) return;
        VideoSettings s = getOrCreateSettings();
        s.setAudioPath(uri.toString());
        sharedViewModel.updateVideoSettings(s);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
