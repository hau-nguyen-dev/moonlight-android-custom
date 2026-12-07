package com.limelight.binding.input.custom_controls.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

public class EditGridBackdropView extends View {
    private final Paint gridPaint = new Paint();
    private final float stepPx;

    public EditGridBackdropView(Context context) {
        super(context);
        float density = context.getResources().getDisplayMetrics().density;
        this.stepPx = 24f * density;
        this.gridPaint.setColor(0x33FFFFFF);
        this.gridPaint.setStrokeWidth(Math.max(1f, density * 0.75f));
        setBackgroundColor(0x55000000);
        setFocusable(false);
        setFocusableInTouchMode(false);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        for (float x = stepPx; x < w; x += stepPx) {
            canvas.drawLine(x, 0, x, h, gridPaint);
        }
        for (float y = stepPx; y < h; y += stepPx) {
            canvas.drawLine(0, y, w, y, gridPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Consume empty-space touches in Edit Mode so they do not click through to StreamView
        return true;
    }
}
