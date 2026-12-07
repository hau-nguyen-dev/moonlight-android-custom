package com.limelight.binding.input.custom_controls.view;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.limelight.binding.input.custom_controls.input.CustomControlDispatcher;
import com.limelight.binding.input.custom_controls.model.CustomControlItem;
import com.limelight.binding.input.custom_controls.model.DrawerDirection;

import java.util.ArrayList;
import java.util.List;

public class ControlDrawerView extends BaseControlView {
    private boolean expanded = false;
    private boolean isPressedDown = false;
    private FrameLayout hostLayout;
    private LinearLayout drawerPanel;
    private final List<ControlButtonView> childViews = new ArrayList<>();

    public ControlDrawerView(Context context, CustomControlItem item, CustomControlDispatcher dispatcher) {
        super(context, item, dispatcher);
    }

    public void attachToHost(FrameLayout hostLayout) {
        this.hostLayout = hostLayout;
        if (expanded) {
            rebuildPanel();
        }
    }

    public void detachPanel() {
        if (drawerPanel != null && hostLayout != null) {
            hostLayout.removeView(drawerPanel);
        }
        drawerPanel = null;
        childViews.clear();
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expand) {
        if (this.expanded == expand) {
            if (expand) {
                repositionPanel();
            }
            return;
        }
        this.expanded = expand;
        if (expand) {
            rebuildPanel();
        } else {
            detachPanel();
        }
        invalidate();
    }

    @Override
    public void setEditMode(boolean editMode) {
        if (this.editMode != editMode) {
            this.editMode = editMode;
            if (editMode && expanded) {
                setExpanded(false);
            }
            resetVisualState();
            invalidate();
        }
    }

    @Override
    public void applyItemStyle() {
        super.applyItemStyle();
        if (expanded) {
            rebuildPanel();
        }
    }

    @Override
    public void resetVisualState() {
        isPressedDown = false;
        for (ControlButtonView childView : childViews) {
            childView.resetVisualState();
        }
        invalidate();
    }

    public void setPanelVisibility(int visibility) {
        if (drawerPanel != null) {
            drawerPanel.setVisibility(visibility);
        }
    }

    public void repositionPanel() {
        if (!expanded || drawerPanel == null || hostLayout == null) {
            return;
        }
        FrameLayout.LayoutParams anchorLp = (FrameLayout.LayoutParams) getLayoutParams();
        if (anchorLp == null) {
            return;
        }
        int anchorW = anchorLp.width > 0 ? anchorLp.width : getWidth();
        int anchorH = anchorLp.height > 0 ? anchorLp.height : getHeight();
        int anchorLeft = anchorLp.leftMargin;
        int anchorTop = anchorLp.topMargin;

        drawerPanel.measure(
                MeasureSpec.makeMeasureSpec(Math.max(1, hostLayout.getWidth()), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(Math.max(1, hostLayout.getHeight()), MeasureSpec.AT_MOST)
        );
        int panelW = drawerPanel.getMeasuredWidth();
        int panelH = drawerPanel.getMeasuredHeight();
        int gap = CustomControlItem.dpToPx(6f, density);

        int panelLeft;
        int panelTop;
        DrawerDirection dir = item.drawerDirection != null ? item.drawerDirection : DrawerDirection.RIGHT;
        switch (dir) {
            case LEFT:
                panelLeft = anchorLeft - gap - panelW;
                panelTop = anchorTop;
                break;
            case UP:
                panelLeft = anchorLeft;
                panelTop = anchorTop - gap - panelH;
                break;
            case DOWN:
            case GRID:
                panelLeft = anchorLeft;
                panelTop = anchorTop + anchorH + gap;
                break;
            case RIGHT:
            default:
                panelLeft = anchorLeft + anchorW + gap;
                panelTop = anchorTop;
                break;
        }

        int maxLeft = Math.max(0, hostLayout.getWidth() - panelW);
        int maxTop = Math.max(0, hostLayout.getHeight() - panelH);
        panelLeft = Math.max(0, Math.min(panelLeft, maxLeft));
        panelTop = Math.max(0, Math.min(panelTop, maxTop));

        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        panelLp.leftMargin = panelLeft;
        panelLp.topMargin = panelTop;
        drawerPanel.setLayoutParams(panelLp);
    }

    private void rebuildPanel() {
        detachPanel();
        if (hostLayout == null || item.children.isEmpty()) {
            return;
        }

        Context ctx = getContext();
        drawerPanel = new LinearLayout(ctx);
        drawerPanel.setFocusable(false);
        drawerPanel.setFocusableInTouchMode(false);

        int pad = CustomControlItem.dpToPx(4f, density);
        drawerPanel.setPadding(pad, pad, pad, pad);

        DrawerDirection dir = item.drawerDirection != null ? item.drawerDirection : DrawerDirection.RIGHT;
        int margin = CustomControlItem.dpToPx(3f, density);

        if (dir == DrawerDirection.GRID) {
            drawerPanel.setOrientation(LinearLayout.VERTICAL);
            int cols = 3;
            LinearLayout currentRow = null;
            for (int i = 0; i < item.children.size(); i++) {
                if (i % cols == 0) {
                    currentRow = new LinearLayout(ctx);
                    currentRow.setOrientation(LinearLayout.HORIZONTAL);
                    drawerPanel.addView(currentRow);
                }
                ControlButtonView childView = buildChildView(item.children.get(i), margin);
                currentRow.addView(childView);
            }
        } else {
            boolean horizontal = (dir == DrawerDirection.LEFT || dir == DrawerDirection.RIGHT);
            drawerPanel.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
            for (CustomControlItem childItem : item.children) {
                ControlButtonView childView = buildChildView(childItem, margin);
                drawerPanel.addView(childView);
            }
        }

        hostLayout.addView(drawerPanel, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        repositionPanel();
    }

    private ControlButtonView buildChildView(CustomControlItem childItem, int marginPx) {
        ControlButtonView childView = new ControlButtonView(getContext(), childItem, dispatcher);
        int wPx = CustomControlItem.dpToPx(childItem.widthDp, density);
        int hPx = CustomControlItem.dpToPx(childItem.heightDp, density);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(wPx, hPx);
        lp.setMargins(marginPx, marginPx, marginPx, marginPx);
        childView.setLayoutParams(lp);
        childView.setOnButtonReleasedListener(new ControlButtonView.OnButtonReleasedListener() {
            @Override
            public void onButtonReleased(CustomControlItem releasedItem, boolean wasToggleable) {
                if (item.autoCollapseOnPress && !wasToggleable) {
                    setExpanded(false);
                }
            }
        });
        childViews.add(childView);
        return childView;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        String indicator = expanded ? " [−]" : " [+]";
        String text = (item.label == null ? "" : item.label) + indicator;
        drawRoundedBox(canvas, isPressedDown || expanded, text.trim());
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
                return true;

            case MotionEvent.ACTION_UP:
                boolean wasPressed = isPressedDown;
                isPressedDown = false;
                if (wasPressed && isPointInsidePaddedBounds(event.getX(), event.getY(), 8f)) {
                    setExpanded(!expanded);
                } else {
                    invalidate();
                }
                return true;

            case MotionEvent.ACTION_CANCEL:
                isPressedDown = false;
                invalidate();
                return true;

            default:
                return false;
        }
    }
}
