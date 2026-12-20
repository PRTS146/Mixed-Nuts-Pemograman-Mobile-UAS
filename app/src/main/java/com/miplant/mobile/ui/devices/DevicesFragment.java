package com.miplant.mobile.ui.devices;
import androidx.recyclerview.widget.DiffUtil;
import java.util.Objects;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.miplant.mobile.MainActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.model.IoTDevice;
import com.miplant.mobile.model.PlantCategory;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.service.DeviceService;
import java.util.ArrayList;
import java.util.List;

public class DevicesFragment extends Fragment {
    private final List<IoTDevice> allDevices = new ArrayList<>();
    private final List<IoTDevice> filtered = new ArrayList<>();
    private String statusFilter = "all", searchQuery = "";
    private boolean hasLoadedOnce = false;

    private RecyclerView rvDevices;
    private View emptyState, loadingOverlay, lineAll, lineOnline, lineOffline;
    private TextView tvAll, tvOnline, tvOffline;
    private DeviceAdapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_devices, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        rvDevices = v.findViewById(R.id.rvDevices);
        emptyState = v.findViewById(R.id.devicesEmptyState);
        loadingOverlay = v.findViewById(R.id.devicesLoadingOverlay);
        tvAll = v.findViewById(R.id.tvTabDevAll);
        tvOnline = v.findViewById(R.id.tvTabDevOnline);
        tvOffline = v.findViewById(R.id.tvTabDevOffline);
        lineAll = v.findViewById(R.id.lineTabDevAll);
        lineOnline = v.findViewById(R.id.lineTabDevOnline);
        lineOffline = v.findViewById(R.id.lineTabDevOffline);

        rvDevices.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new DeviceAdapter();
        rvDevices.setAdapter(adapter);

        v.findViewById(R.id.btnDevicesBack).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(MainActivity.TAB_HOME, null);
        });
        v.findViewById(R.id.btnDevicesRefresh).setOnClickListener(x -> loadDevices(true));
        v.findViewById(R.id.btnRegisterNewDevice).setOnClickListener(x -> startActivity(new Intent(requireContext(), AddDeviceActivity.class)));

        v.findViewById(R.id.tabDevAll).setOnClickListener(x -> { statusFilter = "all"; applyFilters(); });
        v.findViewById(R.id.tabDevOnline).setOnClickListener(x -> { statusFilter = "online"; applyFilters(); });
        v.findViewById(R.id.tabDevOffline).setOnClickListener(x -> { statusFilter = "offline"; applyFilters(); });

        ((EditText) v.findViewById(R.id.etDeviceSearch)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { searchQuery = s.toString(); applyFilters(); }
        });

        loadDevices(true);
    }

    @Override public void onResume() {
        super.onResume();
        if (hasLoadedOnce) loadDevices(false);
    }

    private void loadDevices(boolean showOverlay) {
        if (showOverlay) loadingOverlay.setVisibility(View.VISIBLE);
        long start = System.currentTimeMillis();
        DeviceService.getInstance().fetchDevices(new ServiceCallback<List<IoTDevice>>() {
            @Override public void onSuccess(List<IoTDevice> data) {
                if (!isAdded()) return;
                long wait = showOverlay ? Math.max(0, 900 - (System.currentTimeMillis() - start)) : 0;
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (!isAdded()) return;
                    hasLoadedOnce = true;
                    loadingOverlay.setVisibility(View.GONE);
                    allDevices.clear(); allDevices.addAll(data);
                    applyFilters();
                }, wait);
            }
            @Override public void onError(String message) {
                if (!isAdded()) return;
                hasLoadedOnce = true;
                loadingOverlay.setVisibility(View.GONE);
                applyFilters();
            }
        });
    }

    private void applyFilters() {
        int online = 0;
        for (IoTDevice d : allDevices) if (d.isOnline) online++;
        tvAll.setText("All (" + allDevices.size() + ")");
        tvOnline.setText("● Online (" + online + ")");
        tvOffline.setText("● Offline (" + (allDevices.size() - online) + ")");

        tvAll.setTextColor("all".equals(statusFilter) ? 0xFFF8FAFC : 0xFF94A3B8);
        tvOnline.setTextColor("online".equals(statusFilter) ? 0xFF86EFAC : 0xFF94A3B8);
        tvOffline.setTextColor("offline".equals(statusFilter) ? 0xFFFCA5A5 : 0xFF94A3B8);
        lineAll.setBackgroundColor("all".equals(statusFilter) ? 0xFF38BDF8 : 0x00000000);
        lineOnline.setBackgroundColor("online".equals(statusFilter) ? 0xFF22C55E : 0x00000000);
        lineOffline.setBackgroundColor("offline".equals(statusFilter) ? 0xFFEF4444 : 0x00000000);

        List<IoTDevice> oldList = new ArrayList<>(filtered);
        filtered.clear();
        String q = searchQuery.trim().toLowerCase();
        for (IoTDevice d : allDevices) {
            if ("online".equals(statusFilter) && !d.isOnline) continue;
            if ("offline".equals(statusFilter) && d.isOnline) continue;
            if (!q.isEmpty() && !d.name.toLowerCase().contains(q) && !d.code.toLowerCase().contains(q) && !d.categoryName.toLowerCase().contains(q)) continue;
            filtered.add(d);
        }

        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return oldList.size(); }
            @Override public int getNewListSize() { return filtered.size(); }

            @Override
            public boolean areItemsTheSame(int oldPos, int newPos) {
                return Objects.equals(oldList.get(oldPos).id, filtered.get(newPos).id);
            }

            @Override
            public boolean areContentsTheSame(int oldPos, int newPos) {
                IoTDevice o = oldList.get(oldPos);
                IoTDevice n = filtered.get(newPos);
                return o.isOnline == n.isOnline
                        && Objects.equals(o.name, n.name)
                        && Objects.equals(o.code, n.code)
                        && Objects.equals(o.categoryId, n.categoryId)
                        && Objects.equals(o.categoryName, n.categoryName)
                        && o.soilMoisturePercent == n.soilMoisturePercent
                        && Objects.equals(o.mode, n.mode)
                        && Objects.equals(o.description, n.description);
            }
        });

        emptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        rvDevices.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
        diff.dispatchUpdatesTo(adapter);
    }

    class DeviceAdapter extends RecyclerView.Adapter<DeviceVH> {
        @NonNull @Override public DeviceVH onCreateViewHolder(@NonNull ViewGroup parent, int vt) {
            return new DeviceVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_device_card, parent, false));
        }
        @Override public void onBindViewHolder(@NonNull DeviceVH h, int pos) {
            IoTDevice d = filtered.get(pos);
            PlantCategory cat = PlantCategory.byId(d.categoryId);
            float dp = getResources().getDisplayMetrics().density;
            GradientDrawable iconBg = new GradientDrawable();
            iconBg.setColor(cat.iconBgColor); iconBg.setStroke((int)dp, cat.iconBorderColor); iconBg.setCornerRadius(12*dp);
            h.iconFrame.setBackground(iconBg);
            h.ivCat.setImageResource(cat.iconDrawableRes);

            h.tvName.setText(d.getDisplayTitle());
            h.tvCode.setText("#" + d.code);
            h.tvCat.setText(cat.shortLabel);
            h.tvDesc.setText(d.description);
            h.tvSoil.setText("Soil " + d.soilMoisturePercent + "%");
            h.tvMode.setText(d.mode + " Mode");
            h.statusPill.setBackgroundResource(d.isOnline ? R.drawable.bg_pill_online : R.drawable.bg_pill_offline);
            h.tvStatus.setText(d.isOnline ? "ONLINE" : "OFFLINE");
            h.tvStatus.setTextColor(d.isOnline ? 0xFF86EFAC : 0xFFFCA5A5);

            h.itemView.setOnClickListener(v -> {
                Intent i = new Intent(requireContext(), DeviceConfigActivity.class);
                i.putExtra("deviceId", d.id);
                startActivity(i);
            });
        }
        @Override public int getItemCount() { return filtered.size(); }
    }

    static class DeviceVH extends RecyclerView.ViewHolder {
        View iconFrame, statusPill; ImageView ivCat; TextView tvName, tvCode, tvCat, tvStatus, tvDesc, tvSoil, tvMode;
        DeviceVH(View v) {
            super(v);
            iconFrame=v.findViewById(R.id.devIconFrame); ivCat=v.findViewById(R.id.ivDevCategory);
            tvName=v.findViewById(R.id.tvDevName); tvCode=v.findViewById(R.id.tvDevCode); tvCat=v.findViewById(R.id.tvDevCategory);
            statusPill=v.findViewById(R.id.devStatusPill); tvStatus=v.findViewById(R.id.tvDevStatus);
            tvDesc=v.findViewById(R.id.tvDevDesc); tvSoil=v.findViewById(R.id.tvDevSoilChip); tvMode=v.findViewById(R.id.tvDevModeChip);
        }
    }
}