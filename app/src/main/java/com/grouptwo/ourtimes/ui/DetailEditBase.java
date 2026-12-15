package com.grouptwo.ourtimes.ui;

import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.grouptwo.ourtimes.Constants;
import com.grouptwo.ourtimes.R;
import com.grouptwo.ourtimes.data.entity.MemoryEntity;
import com.grouptwo.ourtimes.ui.viewmodel.MemoryViewModel;
import com.grouptwo.ourtimes.ui.viewmodel.PermissionViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// Base for DetailFragment and EditFragment, contains shared functions
public abstract class DetailEditBase extends Fragment {
    protected PermissionViewModel permissionViewModel;
    protected MemoryViewModel viewModel;

    // Local cache for permissionViewModel's isGranted LiveData value,
    //  simplifying synchronous calls (view setting)
    protected boolean permissionsGranted = false;

    private int rootTopMargin = -1;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permissionViewModel = new ViewModelProvider(requireActivity()).get(PermissionViewModel.class);
        viewModel = new ViewModelProvider(requireActivity()).get(MemoryViewModel.class);
    }

    // Functions that must be implemented
    protected abstract void updatePerms(boolean granted);
    protected abstract void setViews(MemoryEntity memory);

    // Adds top margin to make space for the system's status bar
    protected void setInsets(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, wi) -> {
            int tiMask = WindowInsetsCompat.Type.statusBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.captionBar();
            Insets insets = wi.getInsets(tiMask);

            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            if (rootTopMargin == -1) {
                rootTopMargin = mlp.topMargin;
            }

            mlp.topMargin = (insets.top + rootTopMargin);
            v.setLayoutParams(mlp);

            return WindowInsetsCompat.CONSUMED;
        });
    }

    protected void exitFragment() {
        FragmentManager fm = getParentFragmentManager();
        /* Popping the back stack will raise an exception if the FM's state is saved.
         *  I haven't encountered this in manual testing,
         *  so a warning rather than throwing said exception
         *  may allow the app to continue functioning normally. */
        if (fm.isStateSaved()) {
            return;
        }
        // Popping exits/stops this Fragment as it's at the top of the stack.
        fm.popBackStack();
    }

    protected String formatDate(Long epochTimestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat(Constants.DATE_FMT, Locale.getDefault());
        return sdf.format(new Date(epochTimestamp));
    }

    protected void setImage(MemoryEntity memory, ImageView iv, @Nullable String logcatTag) {
        if (permissionsGranted) {
            try {
                Uri uri = Uri.parse(memory.attachmentUri);
                iv.setImageURI(uri);
            } catch (NullPointerException e) {
                if (logcatTag != null) {
                    Log.w(logcatTag, "URI for memory ID " + memory.id + " is null.");
                }
                setImageToPlaceholder(iv, logcatTag);
            } catch(SecurityException e) {
                // SecurityException is very unlikely since permissions have already been checked,
                //  but I'm leaving this catch block in, just in case.
                if (logcatTag != null) {
                    Log.w(logcatTag, "We don't have permission to access the uri: " + memory.attachmentUri);
                }
                setImageToPlaceholder(iv, logcatTag);
            }
        }
    }

    private void setImageToPlaceholder(ImageView iv, @Nullable String logcatTag) {
        Drawable d = AppCompatResources.getDrawable(requireContext(), R.drawable.placeholder);
        if (d != null) {
            iv.setImageDrawable(d);
        } else {
            Log.w(logcatTag, "setImageToPlaceholder: getDrawable returned null!");
        }
    }
}
