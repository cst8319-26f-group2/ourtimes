package com.grouptwo.ourtimes.ui.gallery;

import android.os.Bundle;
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
        this.binding = FragmentGalleryBinding.inflate(inflater, container, false);
        return this.binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        navController = Navigation.findNavController(binding.getRoot());

        this.adjustView(view);
        this.setupRecyclerView();
        this.setupNavigationHooks();
        this.observeMemories();
    }

    private void adjustView(@NonNull View view) {
        WindowInsetsControllerCompat insetsController = WindowCompat.getInsetsController(this.requireActivity().getWindow(), view);
        insetsController.setAppearanceLightStatusBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());

            int basePadding = this.dpToPx(6);
            binding.rvMemoriesGrid.setPadding(insets.left + basePadding, insets.top + basePadding, insets.right + basePadding, insets.bottom + this.dpToPx(88));

            ViewGroup.MarginLayoutParams fabParams = (ViewGroup.MarginLayoutParams) binding.fabAddMemory.getLayoutParams();
            int baseMargin = this.dpToPx(20);

            fabParams.bottomMargin = insets.bottom + baseMargin;
            fabParams.rightMargin = insets.right + baseMargin;
            binding.fabAddMemory.setLayoutParams(fabParams);

            return windowInsets;
        });
    }

    private void setupRecyclerView() {
        this.binding.rvMemoriesGrid.setLayoutManager(new GridLayoutManager(this.requireContext(), 2));
        this.adapter = new MemoryGridAdapter(this::navigateToEditMemory);

        this.binding.rvMemoriesGrid.setAdapter(adapter);
    }

    private void setupNavigationHooks() {
        this.binding.fabAddMemory.setOnClickListener(click -> this.navigateToCreateMemory());
    }

    // Memories come from Room through the ViewModel. LiveData re-emits whenever the table changes,
    // so the grid refreshes by itself after a memory is added, edited or deleted.
    private void observeMemories() {
        // Activity-scoped so the Edit screen can share the same ViewModel instance
        this.viewModel = new ViewModelProvider(this.requireActivity()).get(MemoryViewModel.class);

        this.viewModel.getAllMemories().observe(this.getViewLifecycleOwner(),
                memories -> this.adapter.setItems(MemoryGalleryItem.fromEntities(memories)));

        this.viewModel.getErrorMessage().observe(this.getViewLifecycleOwner(), message -> {
            if (message != null) {
                Toast.makeText(this.requireContext(), message, Toast.LENGTH_LONG).show();
                this.viewModel.clearError();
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
        return Math.round(dp * this.getResources().getDisplayMetrics().density);
    }
}
