package com.limelight.binding.input.custom_controls.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

import com.limelight.binding.input.custom_controls.input.CustomControlDispatcher;
import com.limelight.binding.input.custom_controls.model.CustomControlItem;

public abstract class BaseControlView extends View {
    public interface EditorListener {
        void onControlTapped(CustomControlItem item, BaseControlView view);

        void onControlMoved(CustomControlItem item, BaseControlView view);

        void onControlDragFinished(CustomControlItem item, BaseControlView view);
    }

    protected final CustomControlItem item;
    protected final CustomControlDispatcher dispatcher;
    protected final float density;
    protected final float scaledDensity;

    protected final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    protected final Paint editBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final RectF drawRect = new RectF();

    protected boolean editMode = false;
    private EditorListener editorListener;

    private final int touchSlop;
    private float dragDownRawX;
    private float dragDownRawY;
    private int dragStartLeft;
    private int dragStartTop;
    private boolean isDragging;

    protected BaseControlView(Context context, CustomControlItem item, CustomControlDispatcher dispatcher) {
        super(context);
        this.item = item;
        this.dispatcher = dispatcher;
        this.density = context.getResources().getDisplayMetrics().density;
        this.scaledDensity = context.getResources().getDisplayMetrics().scaledDensity;
        this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

        setFocusable(false);
        setFocusableInTouchMode(false);

        bgPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        textPaint.setTextAlign(Paint.Align.CENTER);

        editBorderPaint.setStyle(Paint.Style.STROKE);
        editBorderPaint.setColor(0xFF00E676);
        editBorderPaint.setStrokeWidth(Math.max(2f, 2f * density));
        editBorderPaint.setPathEffect(new DashPathEffect(new float[]{8f * density, 4f * density}, 0f));

        applyItemStyle();
    }

    public CustomControlItem getItem() {
        return item;
    }

    public void setEditMode(boolean editMode) {
        if (this.editMode != editMode) {
            this.editMode = editMode;
            resetVisualState();
            invalidate();
        }
    }

    public void setEditorListener(EditorListener listener) {
        this.editorListener = listener;
    }

    public void applyItemStyle() {
        setAlpha(item.opacity);
        textPaint.setColor(item.textColor);
        textPaint.setTextSize(item.textSizeSp * scaledDensity);
        strokePaint.setColor(item.strokeColor);
        strokePaint.setStrokeWidth(item.strokeWidthDp * density);
        invalidate();
    }

    public void resetVisualState() {
        // Subclasses override to clear momentary/latched states cleanly
    }

    protected void drawRoundedBox(Canvas canvas, boolean activeOrPressed, String displayLabel) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float strokeHalf = strokePaint.getStrokeWidth() / 2f;
        drawRect.set(strokeHalf, strokeHalf, w - strokeHalf, h - strokeHalf);
        float radiusPx = Math.min(item.cornerRadiusDp * density, Math.min(w, h) / 2f);

        bgPaint.setColor(activeOrPressed ? item.pressedBgColor : item.bgColor);
        canvas.drawRoundRect(drawRect, radiusPx, radiusPx, bgPaint);

        if (item.strokeWidthDp > 0f) {
            canvas.drawRoundRect(drawRect, radiusPx, radiusPx, strokePaint);
        }

        if (displayLabel != null && !displayLabel.isEmpty()) {
            float maxTextWidth = Math.max(8f, w - 8f * density);
            CharSequence fitted = TextUtils.ellipsize(displayLabel, textPaint, maxTextWidth, TextUtils.TruncateAt.END);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float textY = (h / 2f) - ((fm.ascent + fm.descent) / 2f);
            canvas.drawText(fitted, 0, fitted.length(), w / 2f, textY, textPaint);
        }

        if (editMode) {
            float eb = editBorderPaint.getStrokeWidth() / 2f;
            drawRect.set(eb, eb, w - eb, h - eb);
            canvas.drawRoundRect(drawRect, radiusPx, radiusPx, editBorderPaint);
        }
    }

    protected boolean handleEditModeTouch(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                dragDownRawX = event.getRawX();
                dragDownRawY = event.getRawY();
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) getLayoutParams();
                dragStartLeft = lp != null ? lp.leftMargin : (int) getX();
                dragStartTop = lp != null ? lp.topMargin : (int) getY();
                isDragging = false;
                return true;

            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - dragDownRawX;
                float dy = event.getRawY() - dragDownRawY;
                if (!isDragging && (dx * dx + dy * dy) > (touchSlop * touchSlop)) {
                    isDragging = true;
                }
                if (isDragging && getParent() instanceof View) {
                    View parent = (View) getParent();
                    int containerW = parent.getWidth();
                    int containerH = parent.getHeight();
                    int w = getWidth();
                    int h = getHeight();
                    int newLeft = Math.max(0, Math.min(Math.round(dragStartLeft + dx), Math.max(0, containerW - w)));
                    int newTop = Math.max(0, Math.min(Math.round(dragStartTop + dy), Math.max(0, containerH - h)));

                    FrameLayout.LayoutParams moveLp = (FrameLayout.LayoutParams) getLayoutParams();
                    if (moveLp != null) {
                        moveLp.leftMargin = newLeft;
                        moveLp.topMargin = newTop;
                        setLayoutParams(moveLp);
                    }
                    item.updateRatioFromPosition(newLeft, newTop, w, h, containerW, containerH);
                    if (editorListener != null) {
                        editorListener.onControlMoved(item, this);
                    }
                }
                return true;
            }

            case MotionEvent.ACTION_UP:
                if (isDragging) {
                    if (editorListener != null) {
                        editorListener.onControlDragFinished(item, this);
                    }
                } else {
                    if (editorListener != null) {
                        editorListener.onControlTapped(item, this);
                    }
                }
                isDragging = false;
                return true;

            case MotionEvent.ACTION_CANCEL:
                isDragging = false;
                return true;

            default:
                return false;
        }
    }

    protected boolean isPointInsidePaddedBounds(float x, float y, float paddingDp) {
        float pad = paddingDp * density;
        return x >= -pad && y >= -pad && x <= (getWidth() + pad) && y <= (getHeight() + pad);
    }
}
