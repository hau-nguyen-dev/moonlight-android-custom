package com.limelight.binding.input.custom_controls.view;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.preference.PreferenceManager;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

import com.limelight.binding.input.custom_controls.model.CustomControlItem;

public class FloatingMenuPill extends View {
    private static final String PREF_PILL_X = "custom_controls_pill_x_ratio";
    private static final String PREF_PILL_Y = "custom_controls_pill_y_ratio";

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float density;
    private final int touchSlop;
    private final SharedPreferences prefs;

    private Runnable clickListener;
    private float downRawX;
    private float downRawY;
    private int startLeft;
    private int startTop;
    private boolean dragging;

    public FloatingMenuPill(Context context) {
        super(context);
        this.density = context.getResources().getDisplayMetrics().density;
        this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        this.prefs = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());

        setFocusable(false);
        setFocusableInTouchMode(false);
        setAlpha(0.75f);

        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setColor(0xBB181B20);

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(0x99FFFFFF);
        strokePaint.setStrokeWidth(Math.max(1f, 1.25f * density));

        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setColor(0xFFFFFFFF);
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeWidth(Math.max(2f, 2f * density));
    }

    public void setOnMenuClickListener(Runnable listener) {
        this.clickListener = listener;
    }

    public void applySavedPosition(int containerW, int containerH) {
        if (containerW <= 0 || containerH <= 0) {
            return;
        }
        int sizePx = CustomControlItem.dpToPx(36f, density);
        float xRatio = prefs.getFloat(PREF_PILL_X, 0.5f);
        float yRatio = prefs.getFloat(PREF_PILL_Y, 0.02f);

        int left = Math.round(xRatio * containerW - sizePx / 2f);
        int top = Math.round(yRatio * containerH);
        left = Math.max(0, Math.min(left, Math.max(0, containerW - sizePx)));
        top = Math.max(0, Math.min(top, Math.max(0, containerH - sizePx)));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(sizePx, sizePx);
        lp.leftMargin = left;
        lp.topMargin = top;
        setLayoutParams(lp);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float halfStroke = strokePaint.getStrokeWidth() / 2f;
        rect.set(halfStroke, halfStroke, w - halfStroke, h - halfStroke);
        float radius = Math.min(w, h) / 2f;
        canvas.drawRoundRect(rect, radius, radius, bgPaint);
        canvas.drawRoundRect(rect, radius, radius, strokePaint);

        float cx = w / 2f;
        float cy = h / 2f;
        float halfLine = w * 0.22f;
        float lineGap = h * 0.16f;
        canvas.drawLine(cx - halfLine, cy - lineGap, cx + halfLine, cy - lineGap, iconPaint);
        canvas.drawLine(cx - halfLine, cy, cx + halfLine, cy, iconPaint);
        canvas.drawLine(cx - halfLine, cy + lineGap, cx + halfLine, cy + lineGap, iconPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downRawX = event.getRawX();
                downRawY = event.getRawY();
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) getLayoutParams();
                startLeft = lp != null ? lp.leftMargin : (int) getX();
                startTop = lp != null ? lp.topMargin : (int) getY();
                dragging = false;
                return true;

            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - downRawX;
                float dy = event.getRawY() - downRawY;
                if (!dragging && (dx * dx + dy * dy) > (touchSlop * touchSlop)) {
                    dragging = true;
                }
                if (dragging && getParent() instanceof View) {
                    View parent = (View) getParent();
                    int cw = parent.getWidth();
                    int ch = parent.getHeight();
                    int w = getWidth();
                    int h = getHeight();
                    int newLeft = Math.max(0, Math.min(Math.round(startLeft + dx), Math.max(0, cw - w)));
                    int newTop = Math.max(0, Math.min(Math.round(startTop + dy), Math.max(0, ch - h)));
                    FrameLayout.LayoutParams moveLp = (FrameLayout.LayoutParams) getLayoutParams();
                    if (moveLp != null) {
                        moveLp.leftMargin = newLeft;
                        moveLp.topMargin = newTop;
                        setLayoutParams(moveLp);
                    }
                }
                return true;
            }

            case MotionEvent.ACTION_UP:
                if (dragging && getParent() instanceof View) {
                    View parent = (View) getParent();
                    int cw = parent.getWidth();
                    int ch = parent.getHeight();
                    FrameLayout.LayoutParams endLp = (FrameLayout.LayoutParams) getLayoutParams();
                    if (endLp != null && cw > 0 && ch > 0) {
                        float xRatio = (endLp.leftMargin + getWidth() / 2f) / cw;
                        float yRatio = (float) endLp.topMargin / ch;
                        prefs.edit()
                                .putFloat(PREF_PILL_X, xRatio)
                                .putFloat(PREF_PILL_Y, yRatio)
                                .apply();
                    }
                } else if (clickListener != null) {
                    clickListener.run();
                }
                dragging = false;
                return true;

            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                return true;

            default:
                return false;
        }
    }
}
