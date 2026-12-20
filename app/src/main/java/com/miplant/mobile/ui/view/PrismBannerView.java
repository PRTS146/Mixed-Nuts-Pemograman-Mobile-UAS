package com.miplant.mobile.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class PrismBannerView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public PrismBannerView(Context c) { super(c); linePaint.setStyle(Paint.Style.STROKE); }
    public PrismBannerView(Context c, AttributeSet a) { super(c, a); linePaint.setStyle(Paint.Style.STROKE); }
    public PrismBannerView(Context c, AttributeSet a, int d) { super(c, a, d); linePaint.setStyle(Paint.Style.STROKE); }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF0B1526, 0xFF12223A, 0xFF060D1C}, new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);

        path.reset(); path.moveTo(0, 0); path.lineTo(w*0.67f, 0); path.lineTo(w*0.41f, h); path.lineTo(0, h); path.close();
        paint.setShader(new LinearGradient(0, 0, w*0.67f, h, 0xEB1A304E, 0x7314243B, Shader.TileMode.CLAMP));
        canvas.drawPath(path, paint);

        path.reset(); path.moveTo(w*0.53f, 0); path.lineTo(w, 0); path.lineTo(w, h*0.74f); path.lineTo(w*0.385f, h*0.43f); path.close();
        paint.setShader(new LinearGradient(w, 0, w*0.385f, h*0.74f, 0xC71E375A, 0x38112036, Shader.TileMode.CLAMP));
        canvas.drawPath(path, paint);

        path.reset(); path.moveTo(w, h*0.38f); path.lineTo(w, h); path.lineTo(w*0.405f, h); path.lineTo(w*0.62f, h*0.516f); path.close();
        paint.setShader(new LinearGradient(w*0.4f, h*0.38f, w, h, 0xDB162A45, 0x990C172B, Shader.TileMode.CLAMP));
        canvas.drawPath(path, paint);

        path.reset(); path.moveTo(0, h*0.53f); path.lineTo(w*0.48f, h); path.lineTo(0, h); path.close();
        paint.setShader(null); paint.setColor(0xE00D1A2D); canvas.drawPath(path, paint);

        float dp = getResources().getDisplayMetrics().density;
        linePaint.setStrokeWidth(1.2f * dp); linePaint.setColor(0xFF283A4B);
        canvas.drawLine(w*0.67f, 0, w*0.41f, h, linePaint);
        linePaint.setStrokeWidth(dp); linePaint.setColor(0x3838BDF8);
        canvas.drawLine(w*0.53f, 0, w, h*0.74f, linePaint);

        paint.setShader(new LinearGradient(0, h*0.8f, 0, h, 0x00060D1C, 0xFF060D1C, Shader.TileMode.CLAMP));
        canvas.drawRect(0, h*0.8f, w, h, paint);
    }
}