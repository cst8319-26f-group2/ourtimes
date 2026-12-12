package com.grouptwo.ourtimes.ui.gallery;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;

import com.grouptwo.ourtimes.PermissionViewModel;
import com.grouptwo.ourtimes.databinding.FragmentGalleryBinding;
import com.grouptwo.ourtimes.ui.gallery.adapter.MemoryGridAdapter;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;

public class GalleryFragment extends Fragment {
    private FragmentGalleryBinding binding;
    private MemoryGridAdapter adapter;
    private MemoryViewModel viewModel;
    private NavController navController;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGalleryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        navController = Navigation.findNavController(binding.getRoot());

        adjustView(view);
        setupBanner();
        setupRecyclerView();
        setupNavigationHooks();
        observeMemories();
    }

    private void adjustView(@NonNull View view) {
        WindowInsetsControllerCompat insetsController = WindowCompat.getInsetsController(requireActivity().getWindow(), view);
        insetsController.setAppearanceLightStatusBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());

            int basePadding = dpToPx(6);
            binding.rvMemoriesGrid.setPadding(insets.left + basePadding, insets.top + basePadding, insets.right + basePadding, insets.bottom + dpToPx(88));

            ViewGroup.MarginLayoutParams fabParams = (ViewGroup.MarginLayoutParams) binding.fabAddMemory.getLayoutParams();
            int baseMargin = dpToPx(20);

            fabParams.bottomMargin = insets.bottom + baseMargin;
            fabParams.rightMargin = insets.right + baseMargin;
            binding.fabAddMemory.setLayoutParams(fabParams);

            return windowInsets;
        });
    }

    // "No permissions" banner (warning message, settings button)
    private void setupBanner() {
        // Open app settings (incl. permissions) when button is clicked
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", requireContext().getPackageName(), null);
        intent.setData(uri);
        binding.btnPermissionSettings.setOnClickListener(v -> startActivity(intent));

        // Toggle banner visibility depending on whether permissions were granted or not
        new ViewModelProvider(requireActivity()).get(PermissionViewModel.class)
                .isGranted()
                .observe(getViewLifecycleOwner(), granted -> {
                    if (granted != null && granted) {
                        binding.bannerNoPerms.setVisibility(View.GONE);
                    } else {
                        binding.bannerNoPerms.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void setupRecyclerView() {
        binding.rvMemoriesGrid.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        adapter = new MemoryGridAdapter(this::navigateToEditMemory);

        binding.rvMemoriesGrid.setAdapter(adapter);
    }

    private void setupNavigationHooks() {
        binding.fabAddMemory.setOnClickListener(click -> navigateToCreateMemory());
    }

    // Memories come from Room through the ViewModel. LiveData re-emits whenever the table changes,
    // so the grid refreshes by itself after a memory is added, edited or deleted.
    private void observeMemories() {
        // Activity-scoped so the Edit screen can share the same ViewModel instance
        viewModel = new ViewModelProvider(requireActivity()).get(MemoryViewModel.class);

        viewModel.getAllMemories().observe(getViewLifecycleOwner(),
                memories -> adapter.setItems(MemoryGalleryItem.fromEntities(memories)));

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }

    private void navigateToCreateMemory() {
        // '0' indicates a new memory to Room's auto ID generation
        navController.navigate(GalleryFragmentDirections.actionGalleryFragmentToEditFragment(0));
    }

    private void navigateToEditMemory(MemoryGalleryItem item) {
        navController.navigate(GalleryFragmentDirections.actionGalleryFragmentToDetailFragment(item.memory.id));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        navController = null;
        binding = null;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
