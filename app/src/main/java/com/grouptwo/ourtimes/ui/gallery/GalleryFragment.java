package com.grouptwo.ourtimes.ui.gallery;

import static androidx.core.util.TypedValueCompat.dpToPx;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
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

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.grouptwo.ourtimes.data.entity.MemoryEntity;
import com.grouptwo.ourtimes.ui.viewmodel.PermissionViewModel;
import com.grouptwo.ourtimes.databinding.FragmentGalleryBinding;
import com.grouptwo.ourtimes.ui.gallery.adapter.MemoryGridAdapter;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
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
    private int searchMargin = -1;
    private int fabMarginBottom = -1;

    private String currentQuery = "";

    private final List<MemoryEntity> memories;
    private final Set<Integer> selectedRatings;

    public GalleryFragment() {
        this.memories = new ArrayList<>();
        this.selectedRatings = new TreeSet<>(Collections.reverseOrder());
    }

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
        setupSearchAndFilter();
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
            ViewGroup.MarginLayoutParams fabMlp =
                    (ViewGroup.MarginLayoutParams) binding.fabAddMemory.getLayoutParams();

            if (fabMarginRight == -1) {
                fabMarginRight = fabMlp.rightMargin;
            }
            if (fabMarginBottom == -1) {
                fabMarginBottom = fabMlp.bottomMargin;
            }

            // Offset FAB to reduce chance of mis-taps w/ navbar
            fabMlp.rightMargin = (bi.right + fabMarginRight);
            fabMlp.bottomMargin = (bi.bottom + fabMarginBottom);
            binding.fabAddMemory.setLayoutParams(fabMlp);

            ////////////////
            // SEARCH BAR //
            ////////////////
            ViewGroup.MarginLayoutParams sbMlp =
                    (ViewGroup.MarginLayoutParams) binding.searchBar.getLayoutParams();

            if (searchMargin == -1) {
                // Margin is the same all around but the top margin is what's being affected
                searchMargin = sbMlp.topMargin;
            }

            sbMlp.topMargin = (ti.top + searchMargin);
            binding.searchBar.setLayoutParams(sbMlp);

            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void setupSearchAndFilter() {
        binding.etSearchMemories.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {}

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s != null ? s.toString().trim() : "";
                binding.btnClearSearch.setVisibility(currentQuery.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilters();
            }
        });

        binding.etSearchMemories.setOnEditorActionListener((v, actionId, e) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) {
                return false;
            }

            InputMethodManager imm = (InputMethodManager)
                    requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);

            if (imm != null) {
                imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
            }

            v.clearFocus();
            return true;
        });

            binding.btnClearSearch.setOnClickListener(v -> binding.etSearchMemories.setText(""));
            binding.btnFilterRating.setOnClickListener(this::showRatingFilterDialog);

            updateRatingFilterUI();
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
        binding.etSearchMemories.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {}

            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {}

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                currentQuery = charSequence != null ? charSequence.toString().trim() : "";
                binding.btnClearSearch.setVisibility(currentQuery.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilters();
            }
        });

        binding.etSearchMemories.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) {
                return false;
            }

            InputMethodManager imm = (InputMethodManager) this.requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);

            if (imm != null) {
                imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
            }

            v.clearFocus();
            return true;
        });

        binding.btnClearSearch.setOnClickListener(v -> binding.etSearchMemories.setText(""));
        binding.btnFilterRating.setOnClickListener(this::showRatingFilterDialog);

        this.updateRatingFilterUI();
    }

    private void showRatingFilterDialog(View anchor) {
        final int[] ratingValues = {5, 4, 3, 2, 1};
        final String[] ratingLabels = {"5★", "4★", "3★", "2★", "1★"};

        final boolean[] checkedItems = new boolean[ratingValues.length];
        final Set<Integer> pendingSelection = new TreeSet<>(Collections.reverseOrder());

        pendingSelection.addAll(selectedRatings);

        for (int i = 0; i < ratingValues.length; i++) {
            checkedItems[i] = pendingSelection.contains(ratingValues[i]);
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Filter by Star Rating")
                .setMultiChoiceItems(ratingLabels, checkedItems, (dialog, which, isChecked) -> {
                    if (isChecked) {
                        pendingSelection.add(ratingValues[which]);
                    } else {
                        pendingSelection.remove(ratingValues[which]);
                    }
                })
                .setPositiveButton("Apply", (dialog, which) -> {
                    this.selectedRatings.clear();

                    if (pendingSelection.size() < ratingValues.length) {
                        selectedRatings.addAll(pendingSelection);
                    }

                    updateRatingFilterUI();
                    applyFilters();
                })
                .setNeutralButton("Clear All", (dialog, which) -> {
                    this.selectedRatings.clear();

                    updateRatingFilterUI();
                    applyFilters();
                })
                .show();
    }

    private void updateRatingFilterUI() {
        binding.chipGroupActiveRatings.removeAllViews();

        if (this.selectedRatings.isEmpty()) {
            binding.scrollActiveRatingFilters.setVisibility(View.GONE);
            binding.btnFilterRating.setColorFilter(Color.parseColor("#5C6470"));
            return;
        }

        binding.scrollActiveRatingFilters.setVisibility(View.VISIBLE);
        binding.btnFilterRating.setColorFilter(Color.parseColor("#1A1C1E"));

        int darkColor = Color.parseColor("#1A1C1E");

        for (int rating : this.selectedRatings) {
            Chip chip = new Chip(requireContext());

            chip.setText(String.format(Locale.getDefault(), "%d★", rating));
            chip.setTextColor(Color.WHITE);
            chip.setTextSize(12f);

            chip.setChipBackgroundColor(ColorStateList.valueOf(darkColor));
            chip.setChipStrokeWidth(0f);
            chip.setChipCornerRadius(dpToPx(16, getResources().getDisplayMetrics()));
            chip.setChipMinHeight(dpToPx(32, getResources().getDisplayMetrics()));

            chip.setEnsureMinTouchTargetSize(false);
            chip.setCloseIconVisible(true);
            chip.setCloseIconTint(ColorStateList.valueOf(Color.WHITE));
            chip.setCloseIconSize(dpToPx(14, getResources().getDisplayMetrics()));
            chip.setClickable(false);

            chip.setOnCloseIconClickListener(v -> {
                this.selectedRatings.remove(rating);
                updateRatingFilterUI();
                applyFilters();
            });

            binding.chipGroupActiveRatings.addView(chip);
        }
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
        viewModel.getAllMemories().observe(getViewLifecycleOwner(), memories -> {
            this.memories.clear();

            if (memories != null) {
                this.memories.addAll(memories);
            }

            applyFilters();
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }

    private void applyFilters() {
        if (binding == null) {
            return;
        }

        String query = currentQuery.toLowerCase(Locale.getDefault());
        List<MemoryEntity> filtered = new ArrayList<>();

        for (MemoryEntity memory : memories) {
            if (!selectedRatings.isEmpty() && !selectedRatings.contains(memory.rating)) {
                continue;
            }

            if (!query.isEmpty() && !matchesQuery(memory, query)) {
                continue;
            }

            filtered.add(memory);
        }

        adapter.setItems(MemoryGalleryItem.fromEntities(filtered));

        boolean noMatches = filtered.isEmpty() && !memories.isEmpty();
        binding.tvEmptyFilter.setVisibility(noMatches ? View.VISIBLE : View.GONE);
        binding.rvMemoriesGrid.setVisibility(noMatches ? View.GONE : View.VISIBLE);
    }

    private boolean matchesQuery(MemoryEntity memory, String query) {
        return (memory.title != null && memory.title.toLowerCase(Locale.getDefault()).contains(query))
                || (memory.description != null && memory.description.toLowerCase(Locale.getDefault()).contains(query))
                || (memory.location != null && memory.location.toLowerCase(Locale.getDefault()).contains(query));
    }

    private void navigateToCreateMemory() {
        // '0' indicates a new memory to Room's auto ID generation
        navController.navigate(GalleryFragmentDirections.actionGalleryFragmentToEditFragment(0));
    }

    private void navigateToEditMemory(MemoryGalleryItem item) {
        navController.navigate(GalleryFragmentDirections.actionGalleryFragmentToDetailFragment(item.memory.id));
    }

    private void showRatingFilterDialog(View anchor) {
        final int[] ratingValues = {5, 4, 3, 2, 1};
        final String[] ratingLabels = {"5★", "4★", "3★", "2★", "1★"};

        final boolean[] checkedItems = new boolean[ratingValues.length];
        final Set<Integer> pendingSelection = new TreeSet<>(Collections.reverseOrder());

        pendingSelection.addAll(selectedRatings);

        for (int i = 0; i < ratingValues.length; i++) {
            checkedItems[i] = pendingSelection.contains(ratingValues[i]);
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Filter by Star Rating")
                .setMultiChoiceItems(ratingLabels, checkedItems, (dialog, which, isChecked) -> {
                    if (isChecked) {
                        pendingSelection.add(ratingValues[which]);
                    } else {
                        pendingSelection.remove(ratingValues[which]);
                    }
                })
                .setPositiveButton("Apply", (dialog, which) -> {
                    selectedRatings.clear();

                    if (pendingSelection.size() < ratingValues.length) {
                        selectedRatings.addAll(pendingSelection);
                    }

                    updateRatingFilterUI();
                    applyFilters();
                })
                .setNeutralButton("Clear All", (dialog, which) -> {
                    selectedRatings.clear();

                    updateRatingFilterUI();
                    applyFilters();
                })
                .show();
    }

    private void updateRatingFilterUI() {
        binding.chipGroupActiveRatings.removeAllViews();

        if (selectedRatings.isEmpty()) {
            binding.scrollActiveRatingFilters.setVisibility(View.GONE);
            binding.btnFilterRating.setColorFilter(Color.parseColor("#5C6470"));
            return;
        }

        binding.scrollActiveRatingFilters.setVisibility(View.VISIBLE);
        binding.btnFilterRating.setColorFilter(Color.parseColor("#1A1C1E"));

        int darkColor = Color.parseColor("#1A1C1E");

        // TODO: If there's time check for possible optimizations
        for (int rating : this.selectedRatings) {
            Chip chip = new Chip(requireContext());

            chip.setText(String.format(Locale.getDefault(), "%d★", rating));
            chip.setTextColor(Color.WHITE);
            chip.setTextSize(12f);

            chip.setChipBackgroundColor(ColorStateList.valueOf(darkColor));
            chip.setChipStrokeWidth(0f);
            chip.setChipCornerRadius(dpToPx(16, getResources().getDisplayMetrics()));
            chip.setChipMinHeight(dpToPx(32, getResources().getDisplayMetrics()));

            chip.setEnsureMinTouchTargetSize(false);
            chip.setCloseIconVisible(true);
            chip.setCloseIconTint(ColorStateList.valueOf(Color.WHITE));
            chip.setCloseIconSize(dpToPx(14, getResources().getDisplayMetrics()));
            chip.setClickable(false);

            chip.setOnCloseIconClickListener(v -> {
                selectedRatings.remove(rating);
                updateRatingFilterUI();
                applyFilters();
            });

            binding.chipGroupActiveRatings.addView(chip);
        }
    }

    private void applyFilters() {
        if (binding == null) {
            return;
        }

        String query = currentQuery.toLowerCase(Locale.getDefault());
        List<MemoryEntity> filtered = new ArrayList<>();

        for (MemoryEntity memory : memories) {
            if (!selectedRatings.isEmpty() && !selectedRatings.contains(memory.rating)) {
                continue;
            }

            if (!query.isEmpty() && !matchesQuery(memory, query)) {
                continue;
            }

            filtered.add(memory);
        }

        adapter.setItems(MemoryGalleryItem.fromEntities(filtered));

        boolean noMatches = filtered.isEmpty() && !memories.isEmpty();
        binding.tvEmptyFilter.setVisibility(noMatches ? View.VISIBLE : View.GONE);
        binding.rvMemoriesGrid.setVisibility(noMatches ? View.GONE : View.VISIBLE);
    }

    private boolean matchesQuery(MemoryEntity memory, String query) {
        return (memory.title != null && memory.title.toLowerCase(Locale.getDefault()).contains(query))
                || (memory.description != null && memory.description.toLowerCase(Locale.getDefault()).contains(query))
                || (memory.location != null && memory.location.toLowerCase(Locale.getDefault()).contains(query));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        navController = null;
        binding = null;
    }
}
