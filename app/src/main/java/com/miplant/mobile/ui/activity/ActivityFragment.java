package com.miplant.mobile.ui.activity;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.miplant.mobile.MainActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.model.ActivityEvent;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.service.ActivityService;
import com.miplant.mobile.util.SessionManager;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ActivityFragment extends Fragment {
    private static final String[][] CAT_OPTIONS = {{"all","All"}, {"watering","Watering"}, {"sensor","Alert"}, {"growth","Growth"}, {"system","System"}};
    private static final String[][] TIME_OPTIONS = {{"all","All"}, {"today","Today"}, {"7d","7 Days"}, {"thisMonth","This Month"}, {"3m","3 Months"}, {"calendar","Calendar"}};
    private static final String[] MONTHS = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};

    private final List<ActivityEvent> allEvents = new ArrayList<>();
    private String searchQuery = "", expandedEventId = null;
    private Set<String> appliedCats = new HashSet<>(), draftCats = new HashSet<>();
    private String appliedTime = "all", draftTime = "all";
    private int draftYear = Math.max(2026, Calendar.getInstance().get(Calendar.YEAR));
    private int draftMonth = Calendar.getInstance().get(Calendar.MONTH) + 1;
    private String appliedCalMonth = null;
    private boolean inlineOpen = false;

    private LinearLayout feedContainer;
    private FrameLayout inlineFilterContainer;
    private View dotActive;
    private ImageView ivFilterIcon;
    private BottomSheetDialog bottomSheetDialog;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_activity, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        if (getArguments() != null) expandedEventId = getArguments().getString("eventId", null);
        feedContainer = v.findViewById(R.id.activityFeedContainer);
        inlineFilterContainer = v.findViewById(R.id.inlineFilterContainer);
        dotActive = v.findViewById(R.id.dotActFilterActive);
        ivFilterIcon = v.findViewById(R.id.ivActFilterIcon);

        v.findViewById(R.id.btnActBack).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(MainActivity.TAB_HOME, null);
        });

        ((EditText) v.findViewById(R.id.etActivitySearch)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { searchQuery = s.toString(); renderFeed(); }
        });

        v.findViewById(R.id.btnActFilterToggle).setOnClickListener(x -> toggleFilters());
    }

    @Override public void onResume() {
        super.onResume();
        ActivityService.fetchActivityFeed(new ServiceCallback<List<ActivityEvent>>() {
            @Override public void onSuccess(List<ActivityEvent> data) {
                if (!isAdded()) return;
                allEvents.clear(); allEvents.addAll(data);
                renderFeed();
            }
            @Override public void onError(String msg) {}
        });
    }

    private void toggleFilters() {
        String uiMode = SessionManager.getInstance().getActivityFilterUiMode();
        draftCats = new HashSet<>(appliedCats);
        draftTime = appliedTime;

        if (SessionManager.FILTER_INLINE.equals(uiMode)) {
            inlineOpen = !inlineOpen;
            inlineFilterContainer.setVisibility(inlineOpen ? View.VISIBLE : View.GONE);
            if (inlineOpen) rebuildFilterBody(inlineFilterContainer, false);
        } else {
            inlineOpen = false;
            inlineFilterContainer.setVisibility(View.GONE);
            openBottomSheetFilter();
        }
        updateFilterIconState();
    }

    private void openBottomSheetFilter() {
        bottomSheetDialog = new BottomSheetDialog(requireContext());
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout sheet = new LinearLayout(requireContext());
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackgroundResource(R.drawable.bg_bottom_sheet);
        sheet.setPadding((int)(20*dp), (int)(12*dp), (int)(20*dp), (int)(24*dp));

        View handle = new View(requireContext());
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams((int)(120*dp), (int)(3*dp));
        hlp.gravity = Gravity.CENTER_HORIZONTAL; hlp.bottomMargin = (int)(16*dp);
        handle.setBackgroundColor(0xB8E2E8F0);
        sheet.addView(handle, hlp);

        FrameLayout host = new FrameLayout(requireContext());
        sheet.addView(host);
        rebuildFilterBody(host, true);

        bottomSheetDialog.setContentView(sheet);
        if (bottomSheetDialog.getWindow() != null) bottomSheetDialog.getWindow().findViewById(com.google.android.material.R.id.design_bottom_sheet).setBackgroundColor(android.graphics.Color.TRANSPARENT);
        bottomSheetDialog.show();
    }

    private void rebuildFilterBody(FrameLayout host, boolean inSheet) {
        host.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout body = new LinearLayout(requireContext());
        body.setOrientation(LinearLayout.VERTICAL);

        TextView h1 = new TextView(requireContext());
        h1.setText("EVENT TYPE" + (draftCats.isEmpty() ? "  (Multi-select)" : "  (" + draftCats.size() + " selected)"));
        h1.setTextColor(0xFFCBD5E1); h1.setTextSize(11); h1.setPadding(0, 0, 0, (int)(8*dp));
        body.addView(h1);

        body.addView(buildPillGrid(CAT_OPTIONS, true, host, inSheet));

        TextView h2 = new TextView(requireContext());
        h2.setText("TIME PERIOD"); h2.setTextColor(0xFFCBD5E1); h2.setTextSize(11);
        h2.setPadding(0, (int)(12*dp), 0, (int)(8*dp));
        body.addView(h2);

        body.addView(buildPillGrid(TIME_OPTIONS, false, host, inSheet));

        if ("calendar".equals(draftTime)) {
            LinearLayout calBox = new LinearLayout(requireContext());
            calBox.setOrientation(LinearLayout.VERTICAL);
            calBox.setBackgroundResource(R.drawable.bg_card_inner);
            calBox.setPadding((int)(12*dp), (int)(10*dp), (int)(12*dp), (int)(10*dp));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = (int)(10*dp);
            calBox.setLayoutParams(clp);

            // Year Stepper
            LinearLayout yrRow = new LinearLayout(requireContext());
            yrRow.setGravity(Gravity.CENTER_VERTICAL);
            yrRow.setPadding(0, 0, 0, (int)(8*dp));
            TextView yrLbl = new TextView(requireContext());
            yrLbl.setText("Year"); yrLbl.setTextColor(0xFF94A3B8); yrLbl.setTextSize(11);
            yrLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            yrRow.addView(yrLbl);

            int maxYr = Math.max(2026, Calendar.getInstance().get(Calendar.YEAR));
            TextView prevY = smallBtn("◀", draftYear > 2026);
            prevY.setOnClickListener(v -> { if (draftYear > 2026) { draftYear--; rebuildFilterBody(host, inSheet); } });
            TextView curY = new TextView(requireContext());
            curY.setText("  " + draftYear + "  "); curY.setTextColor(0xFFFFFFFF); curY.setTextSize(13); curY.setTypeface(null, Typeface.BOLD);
            TextView nextY = smallBtn("▶", draftYear < maxYr);
            nextY.setOnClickListener(v -> { if (draftYear < maxYr) { draftYear++; rebuildFilterBody(host, inSheet); } });
            yrRow.addView(prevY); yrRow.addView(curY); yrRow.addView(nextY);
            calBox.addView(yrRow);

            // 4x3 Month Grid
            for (int r = 0; r < 3; r++) {
                LinearLayout mRow = new LinearLayout(requireContext());
                mRow.setPadding(0, (int)(3*dp), 0, (int)(3*dp));
                for (int c = 0; c < 4; c++) {
                    int mNum = r * 4 + c + 1;
                    boolean sel = mNum == draftMonth;
                    TextView cell = new TextView(requireContext());
                    cell.setText(MONTHS[mNum - 1]); cell.setGravity(Gravity.CENTER); cell.setTextSize(11);
                    cell.setTextColor(sel ? 0xFFFFFFFF : 0xFFD1D5DB);
                    cell.setBackgroundResource(sel ? R.drawable.bg_btn_blue : R.drawable.bg_filter_pill);
                    LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, (int)(30*dp), 1f);
                    if (c < 3) mlp.setMarginEnd((int)(6*dp));
                    cell.setLayoutParams(mlp);
                    cell.setOnClickListener(v -> { draftMonth = mNum; rebuildFilterBody(host, inSheet); });
                    mRow.addView(cell);
                }
                calBox.addView(mRow);
            }
            body.addView(calBox);
        }

        // Footer: Reset All + Apply
        LinearLayout foot = new LinearLayout(requireContext());
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(0, (int)(16*dp), 0, (int)(4*dp));
        TextView btnReset = new TextView(requireContext());
        btnReset.setText("Reset All"); btnReset.setTextColor(0xFF94A3B8); btnReset.setTextSize(12);
        btnReset.setOnClickListener(v -> { draftCats.clear(); draftTime = "all"; rebuildFilterBody(host, inSheet); });
        foot.addView(btnReset);
        View sp = new View(requireContext()); sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        foot.addView(sp);

        TextView btnApply = new TextView(requireContext());
        btnApply.setText("Apply"); btnApply.setTextColor(0xFFFFFFFF); btnApply.setTextSize(12); btnApply.setTypeface(null, Typeface.BOLD);
        btnApply.setBackgroundResource(R.drawable.bg_btn_apply_pill);
        btnApply.setPadding((int)(22*dp), (int)(7*dp), (int)(22*dp), (int)(7*dp));
        btnApply.setOnClickListener(v -> {
            appliedCats = new HashSet<>(draftCats);
            appliedTime = draftTime;
            appliedCalMonth = "calendar".equals(appliedTime) ? String.format(Locale.US, "%04d-%02d", draftYear, draftMonth) : null;
            inlineOpen = false;
            inlineFilterContainer.setVisibility(View.GONE);
            if (bottomSheetDialog != null && bottomSheetDialog.isShowing()) bottomSheetDialog.dismiss();
            updateFilterIconState();
            renderFeed();
        });
        foot.addView(btnApply);
        body.addView(foot);
        host.addView(body);
    }

    private TextView smallBtn(String txt, boolean enabled) {
        float dp = getResources().getDisplayMetrics().density;
        TextView t = new TextView(requireContext());
        t.setText(txt); t.setTextColor(enabled ? 0xFFFFFFFF : 0xFF475569); t.setTextSize(12);
        t.setBackgroundResource(R.drawable.bg_filter_pill);
        t.setPadding((int)(10*dp), (int)(4*dp), (int)(10*dp), (int)(4*dp));
        return t;
    }

    private LinearLayout buildPillGrid(String[][] opts, boolean isCat, FrameLayout host, boolean inSheet) {
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < opts.length; i += 3) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setPadding(0, 0, 0, (int)(8*dp));
            for (int c = 0; c < 3; c++) {
                int idx = i + c;
                if (idx >= opts.length) {
                    View empty = new View(requireContext());
                    empty.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
                    row.addView(empty);
                    continue;
                }
                String key = opts[idx][0], label = opts[idx][1];
                boolean sel = isCat ? ("all".equals(key) ? draftCats.isEmpty() : draftCats.contains(key)) : key.equals(draftTime);
                TextView pill = new TextView(requireContext());
                pill.setText(label); pill.setGravity(Gravity.CENTER); pill.setTextSize(12);
                pill.setTextColor(sel ? 0xFFFFFFFF : 0xFFCBD5E1);
                pill.setBackgroundResource(sel ? R.drawable.bg_filter_pill_selected : R.drawable.bg_filter_pill);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int)(34*dp), 1f);
                if (c < 2) lp.setMarginEnd((int)(8*dp));
                pill.setLayoutParams(lp);
                pill.setOnClickListener(v -> {
                    if (isCat) {
                        if ("all".equals(key)) draftCats.clear();
                        else if (draftCats.contains(key)) draftCats.remove(key);
                        else draftCats.add(key);
                    } else {
                        draftTime = key;
                    }
                    rebuildFilterBody(host, inSheet);
                });
                row.addView(pill);
            }
            col.addView(row);
        }
        return col;
    }

    private void updateFilterIconState() {
        boolean active = !appliedCats.isEmpty() || !"all".equals(appliedTime);
        dotActive.setVisibility(active ? View.VISIBLE : View.GONE);
        ivFilterIcon.setColorFilter((active || inlineOpen) ? 0xFF168FFF : 0xFF0F172A);
    }

    private void renderFeed() {
        feedContainer.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        List<ActivityEvent> filtered = ActivityService.filterEvents(allEvents, searchQuery, appliedCats, appliedTime, appliedCalMonth);
        List<ActivityService.MonthGroup> groups = ActivityService.groupByMonth(filtered);

        if (groups.isEmpty()) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setBackgroundResource(R.drawable.bg_card_surface);
            card.setGravity(Gravity.CENTER); card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding((int)(16*dp), (int)(32*dp), (int)(16*dp), (int)(32*dp));
            TextView t1 = new TextView(requireContext()); t1.setText("No matching activity"); t1.setTextColor(0xFFFFFFFF); t1.setTextSize(14); t1.setTypeface(null, Typeface.BOLD);
            TextView t2 = new TextView(requireContext()); t2.setText("Try adjusting your search text, event type, or time period."); t2.setTextColor(0xFFB0B7C3); t2.setTextSize(12); t2.setGravity(Gravity.CENTER);
            card.addView(t1); card.addView(t2);
            feedContainer.addView(card);
            return;
        }

        for (ActivityService.MonthGroup g : groups) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card_surface);
            card.setPadding((int)(16*dp), (int)(16*dp), (int)(16*dp), (int)(10*dp));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = (int)(16*dp);
            card.setLayoutParams(clp);

            LinearLayout hdr = new LinearLayout(requireContext());
            hdr.setGravity(Gravity.CENTER_VERTICAL);
            hdr.setPadding(0, 0, 0, (int)(8*dp));
            TextView ml = new TextView(requireContext());
            ml.setText(g.label); ml.setTextColor(0xFFFFFFFF); ml.setTextSize(19); ml.setTypeface(null, Typeface.BOLD);
            ml.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView cnt = new TextView(requireContext());
            cnt.setText(g.events.size() + (g.events.size() == 1 ? " event" : " events")); cnt.setTextColor(0xFF93C5FD); cnt.setTextSize(11);
            hdr.addView(ml); hdr.addView(cnt);
            card.addView(hdr);

            for (int i = 0; i < g.events.size(); i++) {
                ActivityEvent ev = g.events.get(i);
                ActivityEvent.Template tpl = ActivityEvent.getTemplate(ev.eventType);
                boolean exp = ev.id.equals(expandedEventId);

                LinearLayout itemWrap = new LinearLayout(requireContext());
                itemWrap.setOrientation(LinearLayout.VERTICAL);
                itemWrap.setPadding((int)(4*dp), (int)(13*dp), (int)(4*dp), (int)(13*dp));

                LinearLayout row = new LinearLayout(requireContext());
                row.setGravity(Gravity.CENTER_VERTICAL);

                FrameLayout badge = new FrameLayout(requireContext());
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(tpl.badgeBgColor); bg.setStroke((int)dp, tpl.badgeBorderColor); bg.setCornerRadius(11*dp);
                badge.setBackground(bg);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams((int)(44*dp), (int)(44*dp));
                blp.setMarginEnd((int)(14*dp)); badge.setLayoutParams(blp);
                ImageView ic = new ImageView(requireContext());
                ic.setImageResource(tpl.iconRes); ic.setColorFilter(0xFFFFFFFF);
                badge.addView(ic, new FrameLayout.LayoutParams((int)(20*dp), (int)(20*dp), Gravity.CENTER));
                row.addView(badge);

                LinearLayout col = new LinearLayout(requireContext());
                col.setOrientation(LinearLayout.VERTICAL);
                col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView title = new TextView(requireContext());
                title.setText(exp ? tpl.label : (tpl.label + (ev.deviceName.isEmpty() ? "" : " - " + ev.deviceName)));
                title.setTextColor(0xFFFFFFFF); title.setTextSize(exp ? 14 : 13);
                if (exp) title.setTypeface(null, Typeface.BOLD);
                col.addView(title);
                if (exp && !ev.deviceName.isEmpty()) {
                    TextView dev = new TextView(requireContext()); dev.setText(ev.deviceName); dev.setTextColor(0xFFD1D5DB); dev.setTextSize(12);
                    col.addView(dev);
                }
                TextView ts = new TextView(requireContext());
                ts.setText(ev.timestamp); ts.setTextColor(0xFFB0B7C3); ts.setTextSize(11);
                col.addView(ts);
                row.addView(col);

                ImageView chev = new ImageView(requireContext());
                chev.setImageResource(exp ? R.drawable.ic_chevron_up : R.drawable.ic_chevron_down);
                chev.setLayoutParams(new LinearLayout.LayoutParams((int)(18*dp), (int)(18*dp)));
                row.addView(chev);
                itemWrap.addView(row);

                if (exp) {
                    TextView desc = new TextView(requireContext());
                    desc.setText(ev.description); desc.setTextColor(0xFFD1D5DB); desc.setTextSize(12); desc.setLineSpacing(0f, 1.3f);
                    desc.setPadding(0, (int)(10*dp), 0, 0);
                    itemWrap.addView(desc);
                }

                itemWrap.setOnClickListener(v -> { expandedEventId = exp ? null : ev.id; renderFeed(); });
                card.addView(itemWrap);

                if (i < g.events.size() - 1) {
                    View div = new View(requireContext());
                    div.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int)dp));
                    div.setBackgroundColor(0x24FFFFFF);
                    card.addView(div);
                }
            }
            feedContainer.addView(card);
        }
    }
}