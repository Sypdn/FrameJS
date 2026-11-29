package com.syaepuddin.framejs.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewGroup;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import com.syaepuddin.framejs.R;
import com.syaepuddin.framejs.databinding.ActivityMainBinding;
import com.syaepuddin.framejs.ui.common.GlassHelper;

/**
 * Single Activity penampung Floating Liquid Glass BottomNavigationView dan NavHostFragment.
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private NavController navController;

    private final ActivityResultLauncher<String> requestNotificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                // Permission notification handler
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        configureSystemBarAppearance();
        applyEdgeToEdgeInsets();
        setupNavigation();
        setupLiquidGlassNav();
        checkPermissions();
    }

    private void configureSystemBarAppearance() {
        boolean isNightMode = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(!isNightMode);
            controller.setAppearanceLightNavigationBars(!isNightMode);
        }
    }

    private void applyEdgeToEdgeInsets() {
        final int baseBottomMargin = getResources().getDimensionPixelSize(R.dimen.space_12);
        final int horizontalMargin = getResources().getDimensionPixelSize(R.dimen.space_16);

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootContainer, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());

            // Beri padding status bar pada container fragment agar mesh backdrop tetap edge-to-edge
            binding.navHostFragment.setPadding(insets.left, insets.top, insets.right, 0);

            ViewGroup.MarginLayoutParams lp =
                    (ViewGroup.MarginLayoutParams) binding.bottomNavGlassContainer.getLayoutParams();
            lp.leftMargin = horizontalMargin + insets.left;
            lp.rightMargin = horizontalMargin + insets.right;
            lp.bottomMargin = baseBottomMargin + insets.bottom;
            binding.bottomNavGlassContainer.setLayoutParams(lp);

            return windowInsets;
        });
    }

    private void setupNavigation() {
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment == null) return;

        navController = navHostFragment.getNavController();

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int destinationId = item.getItemId();
            if (navController.getCurrentDestination() != null
                    && navController.getCurrentDestination().getId() == destinationId) {
                return true;
            }
            NavOptions options = GlassHelper.buildFadeSlideNavOptions(
                    navController.getGraph().getStartDestinationId(), true, true
            );
            try {
                navController.navigate(destinationId, null, options);
                return true;
            } catch (IllegalArgumentException e) {
                return false;
            }
        });

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            if (binding.bottomNavigation.getSelectedItemId() != destination.getId()) {
                binding.bottomNavigation.getMenu().findItem(destination.getId()).setChecked(true);
            }
        });
    }

    private void setupLiquidGlassNav() {
        GlassHelper.applyBackdropBlur(
                binding.bottomNavGlassContainer,
                binding.bottomNavBlurBg,
                binding.navHostFragment,
                28f,
                18
        );
    }

    private void checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }
}
