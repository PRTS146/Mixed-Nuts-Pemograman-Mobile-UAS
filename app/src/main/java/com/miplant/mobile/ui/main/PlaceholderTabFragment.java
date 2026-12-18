package com.miplant.mobile.ui.main;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class PlaceholderTabFragment extends Fragment {
    public static PlaceholderTabFragment newInstance(String title) {
        PlaceholderTabFragment f = new PlaceholderTabFragment();
        Bundle b = new Bundle();
        b.putString("title", title);
        f.setArguments(b);
        return f;
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        String title = getArguments() != null ? getArguments().getString("title", "MiPlant") : "MiPlant";
        LinearLayout root = new LinearLayout(requireContext());
        root.setBackgroundColor(0xFF060D1C);
        root.setGravity(Gravity.CENTER);
        root.setOrientation(LinearLayout.VERTICAL);

        TextView tv = new TextView(requireContext());
        tv.setText(title + "\n\nReady for Step 5 / Step 6 CLI");
        tv.setTextColor(0xFFD1D5DB);
        tv.setTextSize(15);
        tv.setGravity(Gravity.CENTER);
        root.addView(tv);
        return root;
    }
}