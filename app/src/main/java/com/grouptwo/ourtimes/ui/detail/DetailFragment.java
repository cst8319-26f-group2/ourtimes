package com.grouptwo.ourtimes.ui.detail;


import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.grouptwo.ourtimes.R;
import com.grouptwo.ourtimes.data.entity.MemoryEntity;
import com.grouptwo.ourtimes.databinding.FragmentDetailBinding;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// TODO: Create base Fragment for DetailFragment and EditFragment to inherit from
public class DetailFragment extends Fragment {
    // For logcat
    private String TAG = "DetailFragment";

    private FragmentDetailBinding binding;
    private MemoryViewModel viewModel;
    private NavController navController;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "ViewCreated");

        viewModel = new ViewModelProvider(requireActivity()).get(MemoryViewModel.class);

        navController = Navigation.findNavController(binding.getRoot());

        if (getArguments() == null || getArguments().isEmpty()) {
            Log.e(TAG, "Args == null OR empty");
            exitFragment();
        }
        DetailFragmentArgs args = DetailFragmentArgs.fromBundle(getArguments());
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

    private void exitFragment() {
        try {
            // Popping exits/stops this Fragment as it's at the top of the stack.
            getParentFragmentManager().popBackStack();
        } catch (Exception e) {
            // TODO: Throw? Or something 'friendlier'? Determine severity of activity/FragmentManager being null
            throw new RuntimeException(e);
        }
    }

    // TODO: Optimize (sets all views whenever memory's LiveData is updated, but what if only one field is changed?)
    private void setViews(MemoryEntity memory) {
        binding.detailTvTitle.setText(memory.title);
        binding.detailTvDescription.setText(memory.description);
        binding.detailTvLocation.setText(memory.location);

        int rating = memory.rating;
        if (rating > 0) {
            if (rating > 5) {
                Log.w(TAG, "unexpected rating of '" + rating +"', capping to 5.");
                binding.detailRating.setRating(5);
            } else {
                binding.detailRating.setRating(rating);
            }
        }

        // TODO: Move date conversion code into separate class? Maybe cache formatted dates for the ViewModel?
        SimpleDateFormat sdf = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        binding.detailTvDate.setText(sdf.format(new Date(memory.timestamp)));

        // TODO: Ensure 'null' URIs fall back to default image
        try {
            // TODO: Ensure URI is an image (get mime type)
            Uri uri = Uri.parse(memory.attachmentUri);
            binding.detailImageView.setImageURI(uri);
        } catch (NullPointerException e) {
            Log.w(TAG, "URI for memory ID " + memory.id + " is null.");
        }

    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        Log.d(TAG, "onDestroyView");
        viewModel = null;
        navController = null;
        binding = null;
    }
}
