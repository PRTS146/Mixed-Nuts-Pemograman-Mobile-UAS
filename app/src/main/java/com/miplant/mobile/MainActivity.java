package com.miplant.mobile;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.miplant.mobile.ui.home.HomeFragment;
import com.miplant.mobile.ui.main.MainViewModel;
import com.miplant.mobile.ui.main.PlaceholderTabFragment;
import com.miplant.mobile.util.NotificationHelper;

public class MainActivity extends AppCompatActivity {
    public static final int TAB_HOME = 0;
    public static final int TAB_DEVICES = 1;
    public static final int TAB_ACTIVITY = 2;
    public static final int TAB_ME = 3;

    private int activeTab = TAB_HOME;
    private boolean updatingNav = false;
    private BottomNavigationView bottomNavView;
    private MainViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NotificationHelper.createChannel(this);
        viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        bottomNavView = findViewById(R.id.bottomNavView);
        bottomNavView.getMenu().findItem(R.id.nav_placeholder).setEnabled(false);

        bottomNavView.setOnItemSelectedListener(item -> {
            if (updatingNav) return true;
            int id = item.getItemId();
            if (id == R.id.nav_placeholder) return false;
            int tab = TAB_HOME;
            if (id == R.id.nav_devices) tab = TAB_DEVICES;
            else if (id == R.id.nav_activity) tab = TAB_ACTIVITY;
            else if (id == R.id.nav_me) tab = TAB_ME;
            switchTab(tab, null);
            return true;
        });

        viewModel.getSelectedTab().observe(this, tabKey -> {
            int tab = keyToTab(tabKey);
            activeTab = tab;
            syncBottomNav(tab);
        });

        findViewById(R.id.btnNavAdd).setOnClickListener(v -> {
            try {
                startActivity(new Intent(this, Class.forName("com.miplant.mobile.ui.devices.AddDeviceActivity")));
            } catch (Exception e) {
                Toast.makeText(this, "Add Device unavailable", Toast.LENGTH_SHORT).show();
            }
        });

        if (savedInstanceState == null) {
            switchTab(TAB_HOME, null);
        } else {
            int restored = keyToTab(viewModel.getSelectedTab().getValue());
            activeTab = restored;
            syncBottomNav(restored);
        }
    }

    public void switchTab(int tab, String deepLinkEventId) {
        activeTab = tab;
        viewModel.setSelectedTab(tabToKey(tab));
        Fragment f = createTabFragment(tab, deepLinkEventId);
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.mainFragmentContainer, f)
                .commit();
        syncBottomNav(tab);
    }

    private void syncBottomNav(int tab) {
        int menuId = R.id.nav_home;
        if (tab == TAB_DEVICES) menuId = R.id.nav_devices;
        else if (tab == TAB_ACTIVITY) menuId = R.id.nav_activity;
        else if (tab == TAB_ME) menuId = R.id.nav_me;
        if (bottomNavView.getSelectedItemId() != menuId) {
            updatingNav = true;
            try {
                bottomNavView.setSelectedItemId(menuId);
            } finally {
                updatingNav = false;
            }
        }
    }

    private static String tabToKey(int tab) {
        if (tab == TAB_DEVICES) return "devices";
        if (tab == TAB_ACTIVITY) return "activity";
        if (tab == TAB_ME) return "me";
        return "home";
    }

    private static int keyToTab(String key) {
        if ("devices".equals(key)) return TAB_DEVICES;
        if ("activity".equals(key)) return TAB_ACTIVITY;
        if ("me".equals(key)) return TAB_ME;
        return TAB_HOME;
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
}