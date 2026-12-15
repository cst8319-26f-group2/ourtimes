package com.grouptwo.ourtimes;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.grouptwo.ourtimes.databinding.ActivityMainBinding;
import com.grouptwo.ourtimes.ui.viewmodel.PermissionViewModel;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";

    private ActivityMainBinding binding;
    private NavController navController;
    private PermissionViewModel permissionViewModel;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> permissionViewModel
                            .setGranted(granted != null && granted)
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        permissionViewModel = new ViewModelProvider(this).get(PermissionViewModel.class);

        // Set layout via ViewBinding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Set up Navigation controller for navigating between Fragments
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
        } else {
            // The app can't run without NavHostFragment so we exit gracefully (and inform us or the user of the error)
            String noHostFragmentError = "ERROR: nav_host_fragment is null";
            Toast.makeText(this, noHostFragmentError, Toast.LENGTH_LONG).show();
            finishAndRemoveTask();
        }

        // If user has light mode enabled, make the status bar icons dark
        if ((getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES) {
            WindowCompat.getInsetsController(getWindow(),
                    getWindow().getDecorView()).setAppearanceLightStatusBars(true);
        }

        // Set up nav guard, ensuring taps around the navbar don't fall through to the app
        ViewCompat.setOnApplyWindowInsetsListener(binding.navGuard,
                (v, wi) -> {
            int bottom = wi.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            lp.height = bottom;
            v.setLayoutParams(lp);
            return WindowInsetsCompat.CONSUMED;
        });

        // Draw a translucent shim over 3-button navbars so that they remain legible
        if (shouldDrawTranslucentNavbar()) {
            // Dark mode was added in A10, where gesture nav became the default,
            //  but 3-button is still an option in A17.
            int translucency = ContextCompat.getColor(this, R.color.translucency);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                /* From 'setNavigationBarColor' doc:
                 *  "if the app targets VANILLA_ICE_CREAM or above,
                 *  the color will be transparent and cannot be changed."
                 * I guess Google forgot about the 3-button navbar because that's crap for usability,
                 * but it can be worked around by setting the nav guard's colour instead */
                binding.navGuard.setBackgroundColor(translucency);
            } else {
                // Override navbar background on a system level
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                getWindow().setNavigationBarColor(translucency);
            }
        }

        // Check for image-reading permission, request if need be
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            // Android 12L (API level 32) or lower
            handlePermission(Manifest.permission.READ_EXTERNAL_STORAGE);
        } else {
            // Android 13 (API level 33) or higher
            handlePermission(Manifest.permission.READ_MEDIA_IMAGES);
        }
    }

    // Check for permission change whenever app is resumed
    //  (e.g. user went to settings and granted/revoked image read perms)
    @Override
    protected void onStart() {
        super.onStart();
        String permission = (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) ?
                Manifest.permission.READ_EXTERNAL_STORAGE : Manifest.permission.READ_MEDIA_IMAGES;

        // True if perms have been granted, otherwise false
        permissionViewModel.setGranted(ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED);
    }

    private void handlePermission(String permission) {
        if (ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED) {
            // Already granted
            permissionViewModel.setGranted(true);
        } else {
            requestPermissionLauncher.launch(permission);
        }
    }

    // Adapted from https://stackoverflow.com/a/79673074
    private boolean shouldDrawTranslucentNavbar() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            // Android 7 or 8, gesture navigation didn't exist yet
            return true;
        }
        try {
            // 0 = 3-button, 1 = 2-button, 2 = gesture
            int navMode = Settings.Secure.getInt(getApplicationContext().getContentResolver(), "navigation_mode");
            return (navMode == 0 || navMode == 1);
        } catch (Settings.SettingNotFoundException e) {
            Log.e(TAG, "Couldn't get navigation mode: setting not found.");
            // A translucent navbar is safer than an illegible navbar
            return true;
        }
    }
}