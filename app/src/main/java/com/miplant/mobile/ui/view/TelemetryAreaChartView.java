package com.miplant.mobile.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

public class TelemetryAreaChartView extends View {
    public interface OnPointSelectedListener { void onPointSelected(int index, String label, int value); }
    private final List<Integer> values = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private String unit = "%";
    private int strokeColor = 0xFFD4844C, fillTop = 0xFFC97A4A, fillBottom = 0xFF7C3E1D, activeIdx = 0;
    private OnPointSelectedListener listener;

    private final Paint gridP = new Paint(Paint.ANTI_ALIAS_FLAG), baseP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint areaP = new Paint(Paint.ANTI_ALIAS_FLAG), lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guideP = new Paint(Paint.ANTI_ALIAS_FLAG), dotFillP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotStrokeP = new Paint(Paint.ANTI_ALIAS_FLAG), haloP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lblP = new Paint(Paint.ANTI_ALIAS_FLAG), actLblP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path areaPath = new Path(), linePath = new Path();
    private float[] xs = new float[0];

    public TelemetryAreaChartView(Context c) { super(c); init(); }
    public TelemetryAreaChartView(Context c, AttributeSet a) { super(c, a); init(); }
    public TelemetryAreaChartView(Context c, AttributeSet a, int d) { super(c, a, d); init(); }

    private void init() {
        float dp = getResources().getDisplayMetrics().density;
        gridP.setColor(0x2494A3B8); gridP.setStrokeWidth(dp); gridP.setPathEffect(new DashPathEffect(new float[]{3*dp, 4*dp}, 0));
        baseP.setColor(0x3894A3B8); baseP.setStrokeWidth(dp);
        lineP.setStyle(Paint.Style.STROKE); lineP.setStrokeWidth(2.2f*dp); lineP.setStrokeCap(Paint.Cap.ROUND); lineP.setStrokeJoin(Paint.Join.ROUND);
        guideP.setStyle(Paint.Style.STROKE); guideP.setStrokeWidth(1.2f*dp); guideP.setPathEffect(new DashPathEffect(new float[]{3*dp, 3*dp}, 0));
        dotStrokeP.setStyle(Paint.Style.STROKE); dotStrokeP.setStrokeWidth(1.8f*dp);
        lblP.setColor(0xFF64748B); lblP.setTextSize(10*dp);
        actLblP.setTextSize(10*dp); actLblP.setFakeBoldText(true);
    }

    public void setChartData(List<Integer> vals, String[] axisLabels, String unit, int stroke, int top, int bot) {
        values.clear(); if (vals != null && !vals.isEmpty()) values.addAll(vals); else values.add(0);
        labels.clear(); if (axisLabels != null) for (String s : axisLabels) labels.add(s);
        this.unit = unit != null ? unit : "%";
        this.strokeColor = stroke; this.fillTop = top; this.fillBottom = bot;
        this.activeIdx = Math.max(0, values.size() - 1);
        invalidate(); notifySel();
    }

    public void setOnPointSelectedListener(OnPointSelectedListener l) { this.listener = l; }

    private void notifySel() {
        if (listener != null && !values.isEmpty()) {
            int i = Math.max(0, Math.min(values.size() - 1, activeIdx));
            listener.onPointSelected(i, i < labels.size() ? labels.get(i) : "Now", values.get(i));
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if ((e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) && xs.length > 0) {
            int best = 0; float dist = Float.MAX_VALUE;
            for (int i = 0; i < xs.length; i++) { float d = Math.abs(xs[i] - e.getX()); if (d < dist) { dist = d; best = i; } }
            if (best != activeIdx) { activeIdx = best; invalidate(); notifySel(); }
            return true;
        }
        return super.onTouchEvent(e);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (values.isEmpty()) return;
        float dp = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        float gutter = 40*dp, top = 14*dp, bot = 26*dp, pLeft = gutter + 10*dp, pW = Math.max(1, w - 14*dp - pLeft);
        float baseY = h - bot, dH = Math.max(1, baseY - top);

        int minV = Integer.MAX_VALUE, maxV = Integer.MIN_VALUE;
        for (int v : values) { if (v < minV) minV = v; if (v > maxV) maxV = v; }
        int span = maxV - minV;
        int sMin = span == 0 ? Math.max(0, minV - 4) : Math.max(0, (int) Math.floor(minV - span * 0.2));
        int sMax = span == 0 ? maxV + 4 : (int) Math.ceil(maxV + span * 0.18);
        int eff = Math.max(1, sMax - sMin), sMid = Math.round((sMin + sMax) / 2f);
        float midY = top + dH * 0.5f;

        lblP.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(sMax + unit, gutter - 4*dp, top + 4*dp, lblP);
        canvas.drawText(sMid + unit, gutter - 4*dp, midY + 4*dp, lblP);
        canvas.drawText(sMin + unit, gutter - 4*dp, baseY + 4*dp, lblP);
        canvas.drawLine(gutter, top, w - 4*dp, top, gridP);
        canvas.drawLine(gutter, midY, w - 4*dp, midY, gridP);
        canvas.drawLine(gutter, baseY, w - 4*dp, baseY, baseP);

        int n = values.size();
        xs = new float[n]; float[] ys = new float[n];
        areaPath.reset(); linePath.reset();
        for (int i = 0; i < n; i++) {
            float x = pLeft + (n == 1 ? 0.5f : (float) i / (n - 1)) * pW;
            float y = baseY - ((float) (values.get(i) - sMin) / eff) * dH;
            xs[i] = x; ys[i] = y;
            if (i == 0) { areaPath.moveTo(x, baseY); areaPath.lineTo(x, y); linePath.moveTo(x, y); }
            else { areaPath.lineTo(x, y); linePath.lineTo(x, y); }
        }
        areaPath.lineTo(xs[n - 1], baseY); areaPath.close();

        areaP.setShader(new LinearGradient(0, top, 0, baseY, (0x85 << 24) | (fillTop & 0xFFFFFF), (0x1A << 24) | (fillBottom & 0xFFFFFF), Shader.TileMode.CLAMP));
        canvas.drawPath(areaPath, areaP);

        int sa = Math.max(0, Math.min(n - 1, activeIdx));
        guideP.setColor((0xBF << 24) | (strokeColor & 0xFFFFFF));
        canvas.drawLine(xs[sa], ys[sa], xs[sa], baseY, guideP);
        lineP.setColor(strokeColor);
        canvas.drawPath(linePath, lineP);

        lblP.setTextAlign(Paint.Align.CENTER); actLblP.setTextAlign(Paint.Align.CENTER); actLblP.setColor(strokeColor);
        for (int i = 0; i < n; i++) {
            boolean act = i == sa;
            if (act) { haloP.setColor((0x3D << 24) | (strokeColor & 0xFFFFFF)); canvas.drawCircle(xs[i], ys[i], 7.5f*dp, haloP); }
            dotFillP.setColor(act ? strokeColor : 0xFF091220); dotStrokeP.setColor(act ? 0xFFFFFFFF : strokeColor);
            float r = (act ? 4.2f : 3.2f) * dp;
            canvas.drawCircle(xs[i], ys[i], r, dotFillP); canvas.drawCircle(xs[i], ys[i], r, dotStrokeP);
            canvas.drawText(i < labels.size() ? labels.get(i) : ("T" + (i + 1)), xs[i], h - 6*dp, act ? actLblP : lblP);
        }
    }
}