package com.grouptwo.ourtimes.ui.edit;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.grouptwo.ourtimes.Constants;
import com.grouptwo.ourtimes.R;
import com.grouptwo.ourtimes.data.entity.MemoryEntity;
import com.grouptwo.ourtimes.databinding.FragmentEditBinding;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;
import com.grouptwo.ourtimes.ui.viewmodel.PermissionViewModel;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

// See DetailFragment for bulk of improvement notes
public class EditFragment extends Fragment {
    // For logcat
    private String TAG = "EditFragment";

    private boolean permissionsGranted = false;
    private String chosenImageUri = null;

    private FragmentEditBinding binding;
    private PermissionViewModel permissionViewModel;
    private MemoryViewModel viewModel;

    private MemoryEntity latestMemoryEntity = null;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permissionViewModel = new ViewModelProvider(requireActivity()).get(PermissionViewModel.class);
        viewModel = new ViewModelProvider(requireActivity()).get(MemoryViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentEditBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        permissionViewModel.isGranted().observe(getViewLifecycleOwner(), this::updatePerms);

        // Args contain the memory ID, or '0' if creating a new memory.
        if (getArguments() == null || getArguments().isEmpty()) {
            Log.e(TAG, "Args == null OR empty");
            exitFragment();
        }
        EditFragmentArgs args = EditFragmentArgs.fromBundle(getArguments());
        if (args.getId() == 0) {
            // Adding a new memory
            binding.editTvDate.setText(formatDate(System.currentTimeMillis()));
        } else {
            // Editing an existing memory
            viewModel.getMemory(args.getId()).observe(getViewLifecycleOwner(), this::setViews);
        }

        // Inflate overflow menu
        binding.editBtnOverflow.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(requireContext(), v);
            menu.getMenuInflater().inflate(R.menu.menu_edit, menu.getMenu());

            menu.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.action_edit_save) {
                    saveMemoryToDatabase();
                    exitFragment();
                    return true;
                } else if (id == R.id.action_edit_cancel) {
                    exitFragment();
                    return true;
                }
                return false;
            });

            menu.show();
        });

        // Image picker
        ActivityResultLauncher<Intent> pickImage = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        // ActivityResult -> Intent -> Uri
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            if ("content".equals(uri.getScheme())) {
                                // Ensure a MediaStore Uri, so that Uris remain valid even if
                                //  permissions are revoked and re-granted.
                                chosenImageUri = uriValidator(uri).toString();
                                binding.editImageView.setImageURI(uri);
                            } else {
                                Toast.makeText(requireContext(),
                                                "Could not persist non-standard Uri: " + uri,
                                                Toast.LENGTH_LONG).show();
                            }
                        }
                    }
                }
        );

        // Launch image picker, if we have perms
        binding.editImageView.setOnClickListener(v -> {
            if (permissionsGranted) {
                Intent i = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                pickImage.launch(i);
            } else {
                Toast.makeText(requireContext(), "OurTimes doesn't have image reading permissions.", Toast.LENGTH_SHORT).show();
            }
        });

        // Calendar callback (set date)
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void updatePerms(boolean granted) {
        permissionsGranted = granted;
        if (binding != null && latestMemoryEntity != null) {
            setImage(latestMemoryEntity);
        }
    }

    // TODO: Enforce constraints (must have a title, description, etc)
    private void saveMemoryToDatabase() {
        String title = binding.editEtTitle.getText().toString();
        String description = binding.editEtDescription.getText().toString();
        String location = binding.editEtLocation.getText().toString();

        int rating = (int) binding.editRating.getRating();
        if (rating > 5) {
            rating = 5;
        } else if (0 > rating) {
            rating = 0;
        }

        long timestamp = -1;
        SimpleDateFormat sdf = new SimpleDateFormat(Constants.DATE_FMT, Locale.getDefault());
        try {
            Date date = sdf.parse(binding.editTvDate.getText().toString());
            timestamp = date.getTime();
        } catch (ParseException e) {
            Log.e(TAG, "saveChanges: ParseException encountered while converting editTvDate string to epoch long.");
        } catch (NullPointerException e) {
            Log.e(TAG, "saveChanges: NullPointerException while getting timestamp from date.");
        }

        if (latestMemoryEntity != null) {
            // Just in case it somehow changes in the middle of execution
            MemoryEntity memory = latestMemoryEntity;

            if (title.isBlank()) {
                title = memory.title;
            } if (description.isBlank()) {
                description = memory.description;
            } if (location.isBlank()) {
                location = memory.location;
            } if (timestamp == -1) {
                timestamp = memory.timestamp;
            } if (chosenImageUri == null) {
                chosenImageUri = memory.attachmentUri;
            }
        } else {
            // New memory but constraints aren't yet implemented (out of time), temporary
            if (title.isBlank()) {
                title = "Untitled";
            } if (description.isBlank()) {
                description = "No description";
            } if (location.isBlank()) {
                location = "Unspecified location";
            } if (timestamp == -1) {
                // TODO untested, would be better to get 00/00/00 date
                timestamp = System.currentTimeMillis();
            }
        }

        // Final check to ensure the attachment is an image
        try {
            String mimeType = requireContext().getContentResolver().getType(Uri.parse(chosenImageUri));
            if (mimeType != null && !mimeType.startsWith("image")) {
                // Not an image, fall back to previous URI
                Toast.makeText(requireContext(), "Attachment doesn't appear to be an image.", Toast.LENGTH_SHORT).show();
                chosenImageUri = (latestMemoryEntity != null) ? latestMemoryEntity.attachmentUri : null;
            }
        } catch (NullPointerException e) {
            Log.d(TAG, "saveChanges: chosenImage Uri (" + chosenImageUri + ") type check failed (NullPointerException)");
        }

        MemoryEntity memory;
        if (latestMemoryEntity == null) {
            // Adding memory
            memory = new MemoryEntity(title, description, rating, timestamp, location, chosenImageUri);
        } else {
            // Editing memory
            memory = new MemoryEntity(latestMemoryEntity.id, title, description, rating, timestamp, location, chosenImageUri);
        }
        viewModel.save(memory);
    }

    private void setViews(MemoryEntity memory) {
        latestMemoryEntity = memory;

        if (!TextUtils.equals(binding.editEtTitle.getHint(), memory.title)) {
            binding.editEtTitle.setHint(memory.title);
        }
        if (!TextUtils.equals(binding.editEtDescription.getHint(), memory.description)) {
            binding.editEtDescription.setHint(memory.description);
        }
        if (!TextUtils.equals(binding.editEtLocation.getHint(), memory.location)) {
            binding.editEtLocation.setHint(memory.location);
        }

        if (binding.editRating.getRating() != memory.rating) {
            int rating = memory.rating;
            if (rating > 0) {
                if (rating > 5) {
                    Log.w(TAG, "unexpected rating of '" + rating + "', capping to 5.");
                    binding.editRating.setRating(5);
                } else {
                    binding.editRating.setRating(rating);
                }
            }
        }

        String date = formatDate(memory.timestamp);
        if (!TextUtils.equals(binding.editTvDate.getText(), date)) {
            binding.editTvDate.setText(date);
        }

        setImage(memory);

        binding.editTvDate.setOnClickListener(v -> {
            DatePickerFragment dpf = new DatePickerFragment(memory.timestamp);
            dpf.show(getParentFragmentManager(), "DatePickerFragment");
        });
    }

    private void setImage(final MemoryEntity memory) {
        if (permissionsGranted) {
            try {
                Uri uri = Uri.parse(memory.attachmentUri);
                binding.editImageView.setImageURI(uri);
            } catch (NullPointerException e) {
                Log.w(TAG, "URI for memory ID " + memory.id + " is null.");
                setImageToPlaceholder();
            } catch (SecurityException e) {
                Log.w(TAG, "We don't have permission to access uri: " + memory.attachmentUri);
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

    private void setImageToPlaceholder() {
        Drawable d = AppCompatResources.getDrawable(requireContext(), R.drawable.placeholder);
        if (d != null) {
            binding.editImageView.setImageDrawable(d);
        } else {
            Log.w(TAG, "setImageToPlaceholder: getDrawable returned null!");
        }
    }

    // Some devices with Play Services call upon Google Photos which has its own quirky Uri scheme.
    //  It also runs into the same "missing image" problem on revoke/re-grant,
    //  so this function converts these URIs into standard MediaStore URIs.
    private Uri uriValidator(Uri uri) {
        String authority = uri.getAuthority();
        if (authority == null || !authority.startsWith("com.google.android.apps.photos.contentprovider")) {
            // Uri is -presumably- standard
            return uri;
        }

        for (String rawSegment : uri.getPathSegments()) {
            String decodedSegment = Uri.decode(rawSegment);
            if (decodedSegment.startsWith("content://media")) {
                // A MediaStore URI has been decoded (e.g. images/media/NUM)
                return Uri.parse(decodedSegment);
            }
        }

        Log.w(TAG, "uriValidator: Uri is non-standard, but Google Photos Uri conversion failed!");
        return uri;
    }

    private String formatDate(Long epochTimestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat(Constants.DATE_FMT, Locale.getDefault());
        return sdf.format(new Date(epochTimestamp));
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
            // Auto-select the memory's existing date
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
}
