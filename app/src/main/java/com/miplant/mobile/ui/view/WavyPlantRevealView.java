package com.miplant.mobile.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class WavyPlantRevealView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath = new Path(), shapePath = new Path();
    private float cycle = 0f;
    private ValueAnimator animator;

    public WavyPlantRevealView(Context c) { super(c); }
    public WavyPlantRevealView(Context c, AttributeSet a) { super(c, a); }
    public WavyPlantRevealView(Context c, AttributeSet a, int d) { super(c, a, d); }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1920);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> { cycle = (float) a.getAnimatedValue(); invalidate(); });
        animator.start();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float sx = w / 100f, sy = h / 100f;

        shapePath.reset();
        shapePath.moveTo(15*sx, 16*sy);
        shapePath.cubicTo(30*sx, 12*sy, 46*sx, 22*sy, 48*sx, 38*sy);
        shapePath.cubicTo(32*sx, 42*sy, 18*sx, 32*sy, 15*sx, 16*sy);
        shapePath.close();

        shapePath.moveTo(88*sx, 10*sy);
        shapePath.cubicTo(70*sx, 8*sy, 54*sx, 20*sy, 52*sx, 38*sy);
        shapePath.cubicTo(68*sx, 42*sy, 84*sx, 30*sy, 88*sx, 10*sy);
        shapePath.close();

        shapePath.addRect(47.5f*sx, 34*sy, 52.5f*sx, 60*sy, Path.Direction.CW);
        shapePath.addOval(26*sx, 54*sy, 74*sx, 72*sy, Path.Direction.CW);
        shapePath.addRoundRect(16*sx, 64*sy, 84*sx, 84*sy, 10*sx, 10*sx, Path.Direction.CW);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF233A56);
        canvas.drawPath(shapePath, paint);

        float p = Math.min(1f, cycle / 0.78f);
        float ease = p < 0.5f ? 4*p*p*p : 1f - (float) Math.pow(-2*p + 2, 3) / 2f;
        float waterY = h * (1.05f - ease * 1.1f);
        float alpha = cycle > 0.86f ? Math.max(0f, 1f - (cycle - 0.86f) / 0.14f) : 1f;

        wavePath.reset();
        wavePath.moveTo(0, h + 10);
        for (int i = 0; i <= 20; i++) {
            float x = (w * i) / 20f;
            float y = waterY + (float) Math.sin((i / 20f) * Math.PI * 2.5 + cycle * Math.PI * 6) * (3.5f * sy);
            wavePath.lineTo(x, y);
        }
        wavePath.lineTo(w, h + 10);
        wavePath.close();

        canvas.save();
        canvas.clipPath(shapePath);
        paint.setColor(0xFF7ED348);
        paint.setAlpha((int) (alpha * 255));
        canvas.drawPath(wavePath, paint);
        canvas.restore();
        paint.setAlpha(255);
    }
}