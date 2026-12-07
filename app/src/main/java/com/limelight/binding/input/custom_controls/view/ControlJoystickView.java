package com.limelight.binding.input.custom_controls.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;

import com.limelight.binding.input.custom_controls.input.CustomControlDispatcher;
import com.limelight.binding.input.custom_controls.model.CustomControlItem;

public class ControlJoystickView extends BaseControlView {
    // sin(22.5 degrees) defines 8 clean 45-degree directional sectors without atan2 jumps
    private static final float DIAGONAL_THRESHOLD = 0.38268f;

    private final Paint deadzonePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint knobPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean isDraggingStick = false;
    private float knobOffsetX = 0f;
    private float knobOffsetY = 0f;

    private boolean activeUp = false;
    private boolean activeDown = false;
    private boolean activeLeft = false;
    private boolean activeRight = false;

    public ControlJoystickView(Context context, CustomControlItem item, CustomControlDispatcher dispatcher) {
        super(context, item, dispatcher);
        deadzonePaint.setStyle(Paint.Style.STROKE);
        deadzonePaint.setStrokeWidth(Math.max(1f, density));
        knobPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    public void resetVisualState() {
        isDraggingStick = false;
        knobOffsetX = 0f;
        knobOffsetY = 0f;
        updateDirections(false, false, false, false);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        float cx = w / 2f;
        float cy = h / 2f;
        float outerRadius = (Math.min(w, h) / 2f) - strokePaint.getStrokeWidth();
        if (outerRadius <= 4f) {
            return;
        }

        bgPaint.setColor(item.bgColor);
        canvas.drawCircle(cx, cy, outerRadius, bgPaint);

        if (item.strokeWidthDp > 0f) {
            canvas.drawCircle(cx, cy, outerRadius, strokePaint);
        }

        float knobRadius = outerRadius * 0.36f;
        float maxTravel = Math.max(1f, outerRadius - knobRadius);
        deadzonePaint.setColor(item.strokeColor & 0x55FFFFFF);
        canvas.drawCircle(cx, cy, maxTravel * item.deadzoneRatio, deadzonePaint);

        if (item.label != null && !item.label.isEmpty() && !isDraggingStick) {
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float textY = cy - ((fm.ascent + fm.descent) / 2f);
            canvas.drawText(item.label, cx, textY, textPaint);
        }

        knobPaint.setColor(isDraggingStick ? item.pressedBgColor : ((item.strokeColor & 0x00FFFFFF) | 0x88000000));
        canvas.drawCircle(cx + knobOffsetX, cy + knobOffsetY, knobRadius, knobPaint);
        if (item.strokeWidthDp > 0f) {
            canvas.drawCircle(cx + knobOffsetX, cy + knobOffsetY, knobRadius, strokePaint);
        }

        if (editMode) {
            canvas.drawCircle(cx, cy, outerRadius, editBorderPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (editMode) {
            return handleEditModeTouch(event);
        }

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                isDraggingStick = true;
                processStickMove(event.getX(), event.getY());
                return true;

            case MotionEvent.ACTION_MOVE:
                if (isDraggingStick) {
                    processStickMove(event.getX(), event.getY());
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                resetVisualState();
                return true;

            default:
                return false;
        }
    }

    private void processStickMove(float touchX, float touchY) {
        float w = getWidth();
        float h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;
        float outerRadius = (Math.min(w, h) / 2f) - strokePaint.getStrokeWidth();
        float knobRadius = outerRadius * 0.36f;
        float maxTravel = Math.max(1f, outerRadius - knobRadius);

        float dx = touchX - cx;
        float dy = touchY - cy;
        float dist = (float) Math.hypot(dx, dy);

        if (dist > maxTravel && dist > 0f) {
            float scale = maxTravel / dist;
            knobOffsetX = dx * scale;
            knobOffsetY = dy * scale;
        } else {
            knobOffsetX = dx;
            knobOffsetY = dy;
        }

        float normMag = Math.min(1f, dist / maxTravel);
        boolean nextUp = false;
        boolean nextDown = false;
        boolean nextLeft = false;
        boolean nextRight = false;

        if (normMag >= item.deadzoneRatio && dist > 0f) {
            if (item.enableDiagonal) {
                float cosX = dx / dist;
                float sinUp = -dy / dist;
                nextUp = sinUp > DIAGONAL_THRESHOLD;
                nextDown = sinUp < -DIAGONAL_THRESHOLD;
                nextRight = cosX > DIAGONAL_THRESHOLD;
                nextLeft = cosX < -DIAGONAL_THRESHOLD;
            } else {
                if (Math.abs(dx) >= Math.abs(dy)) {
                    nextRight = dx > 0f;
                    nextLeft = dx < 0f;
                } else {
                    nextUp = dy < 0f;
                    nextDown = dy > 0f;
                }
            }
        }

        updateDirections(nextUp, nextDown, nextLeft, nextRight);
        invalidate();
    }

    private void updateDirections(boolean nextUp, boolean nextDown, boolean nextLeft, boolean nextRight) {
        if (dispatcher == null) {
            activeUp = nextUp;
            activeDown = nextDown;
            activeLeft = nextLeft;
            activeRight = nextRight;
            return;
        }

        // Release deactivated directions before pressing newly active ones
        if (activeUp && !nextUp) dispatcher.releaseKey(item.upKeyCode);
        if (activeDown && !nextDown) dispatcher.releaseKey(item.downKeyCode);
        if (activeLeft && !nextLeft) dispatcher.releaseKey(item.leftKeyCode);
        if (activeRight && !nextRight) dispatcher.releaseKey(item.rightKeyCode);

        if (!activeUp && nextUp) dispatcher.pressKey(item.upKeyCode);
        if (!activeDown && nextDown) dispatcher.pressKey(item.downKeyCode);
        if (!activeLeft && nextLeft) dispatcher.pressKey(item.leftKeyCode);
        if (!activeRight && nextRight) dispatcher.pressKey(item.rightKeyCode);

        activeUp = nextUp;
        activeDown = nextDown;
        activeLeft = nextLeft;
        activeRight = nextRight;
    }
}
