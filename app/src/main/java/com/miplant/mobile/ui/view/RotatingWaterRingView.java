package com.miplant.mobile.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class RotatingWaterRingView extends View {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private float angle = 0f;
    private boolean spinning = false;
    private ValueAnimator animator;

    public RotatingWaterRingView(Context c) { super(c); init(); }
    public RotatingWaterRingView(Context c, AttributeSet a) { super(c, a); init(); }
    public RotatingWaterRingView(Context c, AttributeSet a, int d) { super(c, a, d); init(); }

    private void init() {
        float dp = getResources().getDisplayMetrics().density;
        trackPaint.setStyle(Paint.Style.STROKE); trackPaint.setStrokeWidth(3.5f * dp); trackPaint.setColor(0x4294A3B8);
        arcPaint.setStyle(Paint.Style.STROKE); arcPaint.setStrokeWidth(3.5f * dp); arcPaint.setStrokeCap(Paint.Cap.ROUND); arcPaint.setColor(0xFF38BDF8);
    }

    public void setRingMode(boolean isWatering, boolean isCooldown, boolean isOffline) {
        trackPaint.setColor(isOffline ? 0x3D64748B : (isCooldown ? 0x6B38BDF8 : (isWatering ? 0x3838BDF8 : 0x4294A3B8)));
        if (isWatering && !spinning) {
            spinning = true;
            if (animator != null) animator.cancel();
            animator = ValueAnimator.ofFloat(0f, 360f);
            animator.setDuration(1100);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> { angle = (float) a.getAnimatedValue(); invalidate(); });
            animator.start();
        } else if (!isWatering && spinning) {
            spinning = false;
            if (animator != null) animator.cancel();
        }
        invalidate();
    }

    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); if (animator != null) animator.cancel(); spinning = false; }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float pad = trackPaint.getStrokeWidth();
        oval.set(pad, pad, getWidth() - pad, getHeight() - pad);
        canvas.drawOval(oval, trackPaint);
        if (spinning) canvas.drawArc(oval, angle, 110f, false, arcPaint);
    }
}