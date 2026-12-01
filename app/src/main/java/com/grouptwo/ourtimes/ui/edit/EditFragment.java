package com.grouptwo.ourtimes.ui.edit;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.grouptwo.ourtimes.data.entity.MemoryEntity;
import com.grouptwo.ourtimes.databinding.FragmentEditBinding;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

// TODO: Create base Fragment for DetailFragment and EditFragment to inherit from
//  also, see DetailFragment for bulk of improvement notes
public class EditFragment extends Fragment {
    // For logcat
    private String TAG = "EditFragment";
    private FragmentEditBinding binding;
    private MemoryViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentEditBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(MemoryViewModel.class);

        if (getArguments() == null || getArguments().isEmpty()) {
            Log.e(TAG, "Args == null OR empty");
            exitFragment();
        }
        EditFragmentArgs args = EditFragmentArgs.fromBundle(getArguments());
        viewModel.getMemory(args.getId()).observe(getViewLifecycleOwner(), this::setViews);

        getParentFragmentManager().setFragmentResultListener("date_rk", getViewLifecycleOwner(),
                ((requestKey, result) -> {
                    Log.d(TAG, "Received listener req");
                    int year = result.getInt("year");
                    int month = result.getInt("month");
                    int dayOfMonth = result.getInt("dayOfMonth");
                    Calendar c = Calendar.getInstance();
                    c.set(year, month, dayOfMonth, 0, 0, 0);
                    binding.editTvDate.setText(formatDate(c.getTimeInMillis()));
                }));
    }

    private void exitFragment() {
        try {
            getActivity().getSupportFragmentManager().popBackStack();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String formatDate(Long epochTimestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
        return sdf.format(new Date(epochTimestamp));
    }

    private void setViews(MemoryEntity memory) {
        binding.editEtTitle.setHint(memory.title);
        binding.editEtDescription.setHint(memory.description);
        binding.editEtLocation.setHint(memory.location);

        int rating = memory.rating;
        if (rating > 0) {
            if (rating > 5) {
                Log.w(TAG, "unexpected rating of '" + rating +"', capping to 5.");
                binding.editRating.setRating(5);
            } else {
                binding.editRating.setRating(rating);
            }
        }

        binding.editTvDate.setText(formatDate(memory.timestamp));

        binding.editTvDate.setOnClickListener(v -> {
            DatePickerFragment dpf = new DatePickerFragment(memory.timestamp);
            dpf.show(getParentFragmentManager(), "DatePickerFragment");
        });

        try {
            Uri uri = Uri.parse(memory.attachmentUri);
            binding.editImageView.setImageURI(uri);
        } catch (NullPointerException e) {
            Log.w(TAG, "URI for memory ID " + memory.id + " is null.");
        }
    }

    public static class DatePickerFragment extends DialogFragment implements DatePickerDialog.OnDateSetListener {
        private final long epochTimestamp;
        DatePickerFragment(long epochTimestamp) {
            this.epochTimestamp = epochTimestamp;
        }

        @NonNull
        @Override
        public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
            final Calendar c = Calendar.getInstance();
            c.setTimeInMillis(epochTimestamp);
            return new DatePickerDialog(requireContext(), this,
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        }

        @Override
        public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
            Log.d("EditFragment", "onDateSet: " + year + ' ' + month + ' ' + dayOfMonth);
            Bundle result = new Bundle();
            result.putInt("year", year);
            result.putInt("month", month);
            result.putInt("dayOfMonth", dayOfMonth);
            getParentFragmentManager().setFragmentResult("date_rk", result);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        viewModel = null;
        binding = null;
    }
}
