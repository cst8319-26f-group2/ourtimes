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
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;

import com.grouptwo.ourtimes.ui.viewmodel.PermissionViewModel;
import com.grouptwo.ourtimes.databinding.FragmentGalleryBinding;
import com.grouptwo.ourtimes.ui.gallery.adapter.MemoryGridAdapter;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;

public class GalleryFragment extends Fragment {
    private FragmentGalleryBinding binding;
    private MemoryGridAdapter adapter;
    private MemoryViewModel viewModel;
    private PermissionViewModel permissionViewModel;
    private NavController navController;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MemoryViewModel.class);
        permissionViewModel = new ViewModelProvider(requireActivity()).get(PermissionViewModel.class);
    }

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

        observePermission();
        setupBanner();
        setupRecyclerView();
        setupNavigationHooks();
        observeMemories();
    }

    private void observePermission() {
        permissionViewModel.isGranted().observe(getViewLifecycleOwner(), granted -> {
            if (granted != null) {
                // Toggle permissions banner visibility
                int visibility = granted ? View.GONE : View.VISIBLE;
                binding.bannerNoPerms.setVisibility(visibility);
                // If the permission status has changed, RV thumbnails need to be rebound
                if (adapter != null) {
                    adapter.setPermissionGranted(granted);
                }
            }
        });
    }

    // "No permissions" banner (warning message, settings button)
    private void setupBanner() {
        // Open app settings (incl. permissions) when button is clicked
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", requireContext().getPackageName(), null);
        intent.setData(uri);
        binding.btnPermissionSettings.setOnClickListener(v -> startActivity(intent));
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
}
