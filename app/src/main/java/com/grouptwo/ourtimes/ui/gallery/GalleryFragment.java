package com.grouptwo.ourtimes.ui.gallery;

import static androidx.core.util.TypedValueCompat.dpToPx;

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
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;
import com.grouptwo.ourtimes.ui.viewmodel.PermissionViewModel;
import com.grouptwo.ourtimes.databinding.FragmentGalleryBinding;
import com.grouptwo.ourtimes.ui.gallery.adapter.MemoryGridAdapter;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class GalleryFragment extends Fragment {
    private static final String KEY_SELECTED_RATINGS = "selected_ratings";

    private FragmentGalleryBinding binding;
    private MemoryGridAdapter adapter;

    private MemoryViewModel viewModel;
    private PermissionViewModel permissionViewModel;

    private NavController navController;

    /* setOnApplyWindowInsetsListener can get called multiple times, it's not really explained why.
     * It runs once on A17 but twice on A7, causing issues when calculating new padding or margins.
     * To work around this I'm storing the base values here; the variable's value is checked,
     *  and if it's -1 (uninitialised) the relevant value is then set,
     *  and from there the variable is referenced instead of the view. */
    private int bannerPaddingTop = -1;
    private int fabMarginRight = -1;
    private int fabMarginBottom = -1;

    private final List<MemoryEntity> memories;
    private final Set<Integer> selectedRatings;

    public GalleryFragment() {
        memories = new ArrayList<>();
        selectedRatings = new TreeSet<>(Collections.reverseOrder());
    }

    private String currentQuery = "";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MemoryViewModel.class);
        permissionViewModel = new ViewModelProvider(requireActivity()).get(PermissionViewModel.class);

        if (savedInstanceState != null) {
            ArrayList<Integer> savedRatings = savedInstanceState.getIntegerArrayList(KEY_SELECTED_RATINGS);

            if (savedRatings != null) {
                selectedRatings.addAll(savedRatings);
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putIntegerArrayList(KEY_SELECTED_RATINGS, new ArrayList<>(selectedRatings));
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
        setupInsetsListener();
        setupBanner();
        setupSearchAndFilter();
        setupRecyclerView();
        setupFloatingActionBar();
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

    // Applies insets in one go, Android 7 seems to have issues with multiple listeners
    private void setupInsetsListener() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(),
                (v, wi) -> {
            int tiMask = WindowInsetsCompat.Type.statusBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.captionBar();
            Insets ti = wi.getInsets(tiMask);

            int biMask = WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.systemGestures()
                    | WindowInsetsCompat.Type.mandatorySystemGestures()
                    | WindowInsetsCompat.Type.tappableElement();
            Insets bi = wi.getInsets(biMask);

            ////////////
            // BANNER //
            ////////////
            if (bannerPaddingTop == -1) {
                bannerPaddingTop = binding.bannerNoPerms.getPaddingTop();
            }

            // Add top padding to perms banner, to account for the system status bar
            int topPadding = (bannerPaddingTop + ti.top);
            binding.bannerNoPerms.setPadding(
                    binding.bannerNoPerms.getPaddingLeft(),
                    topPadding,
                    binding.bannerNoPerms.getPaddingRight(),
                    binding.bannerNoPerms.getPaddingBottom()
            );

            /////////////////////////
            // FLOATING ACTION BAR //
            /////////////////////////
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) binding.fabAddMemory.getLayoutParams();

            if (fabMarginRight == -1) {
                fabMarginRight = mlp.rightMargin;
            }
            if (fabMarginBottom == -1) {
                fabMarginBottom = mlp.bottomMargin;
            }

            // Offset FAB to reduce chance of mis-taps w/ navbar
            mlp.rightMargin = (bi.right + fabMarginRight);
            mlp.bottomMargin = (bi.bottom + fabMarginBottom);
            binding.fabAddMemory.setLayoutParams(mlp);

            //////////////////
            // RECYCLERVIEW //
            //////////////////
            binding.rvMemoriesGrid.setPadding(
                    binding.rvMemoriesGrid.getPaddingLeft(),
                    ti.top,
                    binding.rvMemoriesGrid.getPaddingRight(),
                    bi.bottom
            );

            return WindowInsetsCompat.CONSUMED;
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

    private void setupSearchAndFilter() {
    }

    private void setupRecyclerView() {
        binding.rvMemoriesGrid.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        adapter = new MemoryGridAdapter(this::navigateToEditMemory);

        binding.rvMemoriesGrid.setAdapter(adapter);
    }

    private void setupFloatingActionBar() {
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
