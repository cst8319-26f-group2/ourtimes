package com.grouptwo.ourtimes.ui.detail;


import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.grouptwo.ourtimes.Constants;
import com.grouptwo.ourtimes.R;
import com.grouptwo.ourtimes.data.entity.MemoryEntity;
import com.grouptwo.ourtimes.databinding.FragmentDetailBinding;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;
import com.grouptwo.ourtimes.ui.viewmodel.PermissionViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DetailFragment extends Fragment {
    // For logcat
    private String TAG = "DetailFragment";

    // Local cache for permissionViewModel's isGranted LiveData value,
    //  simplifying synchronous calls (view setting)
    private boolean permissionsGranted = false;

    private FragmentDetailBinding binding;
    private PermissionViewModel permissionViewModel;
    private MemoryViewModel viewModel;
    private NavController navController;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permissionViewModel = new ViewModelProvider(requireActivity()).get(PermissionViewModel.class);
        viewModel = new ViewModelProvider(requireActivity()).get(MemoryViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        navController = Navigation.findNavController(binding.getRoot());

        // Args contain the ID of the memory we're viewing.
        if (getArguments() == null || getArguments().isEmpty()) {
            Log.e(TAG, "Args == null OR empty");
            exitFragment();
        }
        DetailFragmentArgs args = DetailFragmentArgs.fromBundle(getArguments());

        permissionViewModel.isGranted().observe(getViewLifecycleOwner(), this::updatePerms);
        viewModel.getMemory(args.getId()).observe(getViewLifecycleOwner(), this::setViews);

        binding.detailBtnOverflow.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(requireContext(), v);
            menu.getMenuInflater().inflate(R.menu.menu_detail, menu.getMenu());

            menu.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.action_detail_edit) {
                    navController.navigate(DetailFragmentDirections.actionDetailFragmentToEditFragment(args.getId()));
                    return true;
                } else if (id == R.id.action_detail_delete) {
                    int memoryId = args.getId();
                    // Stop observing data (prevents a crash)
                    viewModel.getMemory(memoryId).removeObservers(getViewLifecycleOwner());
                    viewModel.deleteById(memoryId);
                    exitFragment();
                    // Still returns after exitFragment is called
                    return true;
                }
                return false;
            });

            menu.show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        navController = null;
        binding = null;
    }

    private void updatePerms(boolean granted) {
        permissionsGranted = granted;
    }

    private void setViews(MemoryEntity memory) {
        if (!TextUtils.equals(binding.detailTvTitle.getText(), memory.title)) {
            binding.detailTvTitle.setText(memory.title);
        }
        if (!TextUtils.equals(binding.detailTvDescription.getText(), memory.description)) {
            binding.detailTvDescription.setText(memory.description);
        }
        if (!TextUtils.equals(binding.detailTvLocation.getText(), memory.location)) {
            binding.detailTvLocation.setText(memory.location);
        }

        if (binding.detailRating.getRating() != memory.rating) {
            int rating = memory.rating;
            if (rating > 0) {
                if (rating > 5) {
                    Log.w(TAG, "unexpected rating of '" + rating + "', capping to 5.");
                    binding.detailRating.setRating(5);
                } else {
                    binding.detailRating.setRating(rating);
                }
            }
        }

        // TODO: Consider caching formatted dates in ViewModel
        String date = formatDate(memory.timestamp);
        if (!TextUtils.equals(binding.detailTvDate.getText(), date)) {
            binding.detailTvDate.setText(date);
        }

        if (permissionsGranted) {
            try {
                Uri uri = Uri.parse(memory.attachmentUri);
                binding.detailImageView.setImageURI(uri);
            } catch (NullPointerException e) {
                Log.w(TAG, "URI for memory ID " + memory.id + " is null.");
                setImageToPlaceholder();
            } catch (SecurityException e) {
                // No permission, not sure how this'd still occur, but it's better safe than sorry.
                Log.e(TAG, "We don't have permission to access uri: " + memory.attachmentUri);
                setImageToPlaceholder();
            }
        } else {
            setImageToPlaceholder();
        }
    }

    private void exitFragment() {
        FragmentManager fm = getParentFragmentManager();
        /* Popping the back stack will raise an exception if the FM's state is saved.
         *  I haven't encountered this in manual testing,
         *  so a warning rather than throwing said exception
         *  may allow the app to continue functioning normally. */
        if (fm.isStateSaved()) {
            return;
        }
        // Popping exits/stops this Fragment as it's at the top of the stack.
        getParentFragmentManager().popBackStack();
    }

    private String formatDate(Long epochTimestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat(Constants.DATE_FMT, Locale.getDefault());
        return sdf.format(new Date(epochTimestamp));
    }

    private void setImageToPlaceholder() {
        Drawable d = AppCompatResources.getDrawable(requireContext(), R.drawable.placeholder);
        if (d != null) {
            binding.detailImageView.setImageDrawable(d);
        } else {
            Log.w(TAG, "setImageToPlaceholder: getDrawable returned null!");
        }
    }
}
