package com.limelight.binding.input.custom_controls.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;

import com.limelight.binding.input.custom_controls.input.CustomControlDispatcher;
import com.limelight.binding.input.custom_controls.model.CustomControlItem;

public class ControlButtonView extends BaseControlView {
    public interface OnButtonReleasedListener {
        void onButtonReleased(CustomControlItem item, boolean wasToggleable);
    }

    private final Paint toggleDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean isPressedDown = false;
    private boolean isLatched = false;
    private OnButtonReleasedListener releasedListener;

    public ControlButtonView(Context context, CustomControlItem item, CustomControlDispatcher dispatcher) {
        super(context, item, dispatcher);
        toggleDotPaint.setStyle(Paint.Style.FILL);
    }

    public void setOnButtonReleasedListener(OnButtonReleasedListener listener) {
        this.releasedListener = listener;
    }

    @Override
    public void resetVisualState() {
        isPressedDown = false;
        isLatched = false;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        boolean active = isPressedDown || isLatched;
        drawRoundedBox(canvas, active, item.label);

        if (item.toggleable) {
            float dotRadius = Math.max(2.5f, 3f * density);
            float margin = Math.max(6f, 7f * density);
            toggleDotPaint.setColor(isLatched ? 0xFF00E676 : (item.strokeColor & 0xAAFFFFFF));
            canvas.drawCircle(getWidth() - margin, margin, dotRadius, toggleDotPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (editMode) {
            return handleEditModeTouch(event);
        }

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                isPressedDown = true;
                invalidate();
                if (!item.toggleable && dispatcher != null) {
                    dispatcher.pressActions(item.actions);
                }
                return true;

            case MotionEvent.ACTION_UP: {
                boolean wasPressed = isPressedDown;
                isPressedDown = false;
                if (item.toggleable) {
                    if (wasPressed && isPointInsidePaddedBounds(event.getX(), event.getY(), 8f)) {
                        isLatched = !isLatched;
                        if (dispatcher != null) {
                            if (isLatched) {
                                dispatcher.pressActions(item.actions);
                            } else {
                                dispatcher.releaseActions(item.actions);
                            }
                        }
                    }
                    invalidate();
                    if (releasedListener != null) {
                        releasedListener.onButtonReleased(item, true);
                    }
                } else {
                    invalidate();
                    if (wasPressed && dispatcher != null) {
                        dispatcher.releaseActions(item.actions);
                    }
                    if (releasedListener != null) {
                        releasedListener.onButtonReleased(item, false);
                    }
                }
                return true;
            }

            case MotionEvent.ACTION_CANCEL:
                boolean wasPressed = isPressedDown;
                isPressedDown = false;
                invalidate();
                if (!item.toggleable && wasPressed && dispatcher != null) {
                    dispatcher.releaseActions(item.actions);
                }
                return true;

            default:
                return false;
        }
    }
}
