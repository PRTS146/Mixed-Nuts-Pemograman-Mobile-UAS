package com.miplant.mobile.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class WeatherHeroBackdropView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wave = new Path();
    private final RectF rect = new RectF();
    private String condition = "partly";
    private boolean isNight = false;

    public WeatherHeroBackdropView(Context c) { super(c); }
    public WeatherHeroBackdropView(Context c, AttributeSet a) { super(c, a); }
    public WeatherHeroBackdropView(Context c, AttributeSet a, int d) { super(c, a, d); }

    public void setWeatherTheme(String cond, boolean night) {
        this.condition = cond != null ? cond : "partly";
        this.isNight = night;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float r = 22f * getResources().getDisplayMetrics().density;
        int c1, c2, c3, glow;
        if ("clear".equals(condition) && isNight) { c1=0xFF0D1B44; c2=0xFF182C61; c3=0xFF0A132C; glow=0x5560A5FA; }
        else if ("clear".equals(condition)) { c1=0xFF0E4E96; c2=0xFF1B74C4; c3=0xFF0F3366; glow=0x55FBBF24; }
        else if ("cloud".equals(condition)) { c1=0xFF1C304E; c2=0xFF294366; c3=0xFF132238; glow=0x5594A3B8; }
        else if ("rain".equals(condition) || "drizzle".equals(condition)) { c1=0xFF0E335C; c2=0xFF134D78; c3=0xFF0A1E38; glow=0x5538BDF8; }
        else if ("storm".equals(condition)) { c1=0xFF231D57; c2=0xFF372B7A; c3=0xFF121638; glow=0x55A855F7; }
        else { c1=0xFF14427A; c2=0xFF1E5B9A; c3=0xFF10274A; glow=0x55F59E0B; }

        rect.set(0, 0, w, h);
        paint.setShader(new LinearGradient(0, 0, w, h, new int[]{c1, c2, c3}, new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, r, r, paint);
        paint.setShader(new RadialGradient(w * 0.78f, h * 0.34f, w * 0.45f, glow, 0x00000000, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, r, r, paint);
        paint.setShader(null);
        paint.setColor(0x0DFFFFFF);
        wave.reset();
        wave.moveTo(0, h * 0.75f);
        wave.cubicTo(w * 0.28f, h * 0.62f, w * 0.62f, h * 0.88f, w, h * 0.68f);
        wave.lineTo(w, h); wave.lineTo(0, h); wave.close();
        canvas.drawPath(wave, paint);
    }
}