package com.miplant.mobile;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.miplant.mobile.ui.home.HomeFragment;
import com.miplant.mobile.ui.main.MainViewModel;
import com.miplant.mobile.ui.main.PlaceholderTabFragment;

public class MainActivity extends AppCompatActivity {
    public static final int TAB_HOME = 0;
    public static final int TAB_DEVICES = 1;
    public static final int TAB_ACTIVITY = 2;
    public static final int TAB_ME = 3;

    private int activeTab = TAB_HOME;
    private ImageView ivHome, ivDevices, ivActivity, ivMe;
    private TextView tvHome, tvDevices, tvActivity, tvMe;
    private MainViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        ivHome = findViewById(R.id.ivNavHome);
        ivDevices = findViewById(R.id.ivNavDevices);
        ivActivity = findViewById(R.id.ivNavActivity);
        ivMe = findViewById(R.id.ivNavMe);
        tvHome = findViewById(R.id.tvNavHome);
        tvDevices = findViewById(R.id.tvNavDevices);
        tvActivity = findViewById(R.id.tvNavActivity);
        tvMe = findViewById(R.id.tvNavMe);

        findViewById(R.id.navHome).setOnClickListener(v -> switchTab(TAB_HOME, null));
        findViewById(R.id.navDevices).setOnClickListener(v -> switchTab(TAB_DEVICES, null));
        findViewById(R.id.navActivity).setOnClickListener(v -> switchTab(TAB_ACTIVITY, null));
        findViewById(R.id.navMe).setOnClickListener(v -> switchTab(TAB_ME, null));
        findViewById(R.id.btnNavAdd).setOnClickListener(v -> {
            try {
                startActivity(new Intent(this, Class.forName("com.miplant.mobile.ui.devices.AddDeviceActivity")));
            } catch (Exception e) {
                Toast.makeText(this, "Add Device will be added in Step 5", Toast.LENGTH_SHORT).show();
            }
        });

        if (savedInstanceState == null) switchTab(TAB_HOME, null);
    }

    public void switchTab(int tab, String deepLinkEventId) {
        activeTab = tab;
        Fragment f = createTabFragment(tab, deepLinkEventId);
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.mainFragmentContainer, f)
                .commit();
        updateBottomNavStyles();
    }

    private Fragment createTabFragment(int tab, String deepLinkEventId) {
        if (tab == TAB_HOME) return new HomeFragment();
        String clsName = tab == TAB_DEVICES ? "com.miplant.mobile.ui.devices.DevicesFragment"
                : (tab == TAB_ACTIVITY ? "com.miplant.mobile.ui.activity.ActivityFragment"
                : "com.miplant.mobile.ui.profile.ProfileFragment");
        try {
            Fragment f = (Fragment) Class.forName(clsName).getDeclaredConstructor().newInstance();
            if (deepLinkEventId != null) {
                Bundle b = new Bundle();
                b.putString("eventId", deepLinkEventId);
                f.setArguments(b);
            }
            return f;
        } catch (Exception e) {
            String title = tab == TAB_DEVICES ? "Device Manager" : (tab == TAB_ACTIVITY ? "Activity" : "Profile");
            return PlaceholderTabFragment.newInstance(title);
        }
    }

    private void updateBottomNavStyles() {
        applyTab(ivHome, tvHome, activeTab == TAB_HOME, 0xFF168FFF, 0xFF475569);
        applyTab(ivDevices, tvDevices, activeTab == TAB_DEVICES, 0xFF168FFF, 0xFF475569);
        applyTab(ivActivity, tvActivity, activeTab == TAB_ACTIVITY, 0xFF168FFF, 0xFF475569);
        applyTab(ivMe, tvMe, activeTab == TAB_ME, 0xFF168FFF, 0xFF334155);
    }

    private void applyTab(ImageView iv, TextView tv, boolean act, int aCol, int iCol) {
        iv.setColorFilter(act ? aCol : iCol);
        tv.setTextColor(act ? aCol : 0xFF475569);
        tv.setTypeface(null, act ? Typeface.BOLD : Typeface.NORMAL);
    }
}