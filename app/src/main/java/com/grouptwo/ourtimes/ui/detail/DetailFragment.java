package com.grouptwo.ourtimes.ui.detail;


import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;
import com.grouptwo.ourtimes.databinding.FragmentDetailBinding;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DetailFragment extends Fragment {
    // For logcat
    private String TAG = "DetailFragment";

    private FragmentDetailBinding binding;
    private MemoryViewModel viewModel;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
        if (getArguments() == null || getArguments().isEmpty()) {
            Log.e(TAG, "Args == null OR empty");
            exitFragment();
        }
        DetailFragmentArgs args = DetailFragmentArgs.fromBundle(getArguments());
        viewModel.getMemory(args.getId()).observe(getViewLifecycleOwner(), this::setViews);
    }

    private void exitFragment() {
        try {
            // Popping exits/stops this Fragment as it's at the top of the stack.
            getActivity().getSupportFragmentManager().popBackStack();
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

        // TODO: Ensure values are capped elsewhere (0/null to 5)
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
        binding = null;
    }

    @Override
    public void onStop() {
        super.onStop();
        viewModel = null;
    }
}
