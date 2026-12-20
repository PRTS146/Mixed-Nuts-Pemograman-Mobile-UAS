package com.miplant.mobile.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

public class CurvedHeaderView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    public CurvedHeaderView(Context c) { super(c); paint.setColor(0xFF141F30); }
    public CurvedHeaderView(Context c, AttributeSet a) { super(c, a); paint.setColor(0xFF141F30); }
    public CurvedHeaderView(Context c, AttributeSet a, int d) { super(c, a, d); paint.setColor(0xFF141F30); }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight(), curve = 26f * getResources().getDisplayMetrics().density;
        float flat = Math.max(0, h - curve);
        path.reset(); path.moveTo(0, 0); path.lineTo(w, 0); path.lineTo(w, flat);
        path.quadTo(w / 2f, h, 0, flat); path.close();
        canvas.drawPath(path, paint);
    }
}