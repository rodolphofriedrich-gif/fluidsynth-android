package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/** Slider vertical compacto para os controles de timbre CS-80. */
public final class VerticalSliderView extends View {
    public interface Listener {
        void onSliderChanged(VerticalSliderView slider, float value, boolean tracking);
    }

    private final Paint rail = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF railRect = new RectF();
    private final float density;
    private float value;
    private float touchStartY;
    private float startValue;
    private Listener listener;

    public VerticalSliderView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        rail.setColor(AppUi.CONTROL);
        rail.setStyle(Paint.Style.FILL);
        fill.setColor(VisualTheme.ACCENT);
        fill.setStyle(Paint.Style.FILL);
        thumb.setColor(Color.rgb(190, 211, 235));
        thumb.setStyle(Paint.Style.FILL);
        thumbEdge.setColor(VisualTheme.ACCENT_WARM);
        thumbEdge.setStyle(Paint.Style.STROKE);
        thumbEdge.setStrokeWidth(1.5f * density);
        setClickable(true);
        setFocusable(true);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setValue(float value) {
        this.value = clamp(value);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = Math.round(36f * density);
        int height = Math.round(104f * density);
        setMeasuredDimension(resolveSize(width, widthMeasureSpec),
                resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float centerX = getWidth() / 2f;
        float top = 7f * density;
        float bottom = getHeight() - 7f * density;
        float railWidth = 5f * density;
        float thumbRadius = 8f * density;
        float travelTop = top + thumbRadius;
        float travelBottom = bottom - thumbRadius;
        float thumbY = travelBottom - (travelBottom - travelTop) * value;

        railRect.set(centerX - railWidth / 2f, top, centerX + railWidth / 2f, bottom);
        canvas.drawRoundRect(railRect, railWidth, railWidth, rail);
        railRect.set(centerX - railWidth / 2f, thumbY, centerX + railWidth / 2f, bottom);
        canvas.drawRoundRect(railRect, railWidth, railWidth, fill);
        canvas.drawCircle(centerX, thumbY, thumbRadius, thumb);
        canvas.drawCircle(centerX, thumbY, thumbRadius, thumbEdge);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;
        float thumbRadius = 8f * density;
        float top = 7f * density + thumbRadius;
        float bottom = getHeight() - 7f * density - thumbRadius;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchStartY = event.getY();
                startValue = value;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                updateFromTouch(event.getY(), true);
                return true;
            case MotionEvent.ACTION_MOVE:
                updateFromTouch(event.getY(), true);
                return true;
            case MotionEvent.ACTION_UP:
                updateFromTouch(event.getY(), false);
                performClick();
                releaseParent();
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (listener != null) listener.onSliderChanged(this, value, false);
                releaseParent();
                return true;
            default:
                return true;
        }
    }

    private void updateFromTouch(float y, boolean tracking) {
        float thumbRadius = 8f * density;
        float top = 7f * density + thumbRadius;
        float bottom = getHeight() - 7f * density - thumbRadius;
        float next = clamp(1f - (y - top) / Math.max(1f, bottom - top));
        if (next != value) {
            value = next;
            invalidate();
            if (listener != null) listener.onSliderChanged(this, value, tracking);
        } else if (!tracking && listener != null) {
            listener.onSliderChanged(this, value, false);
        }
    }

    private void releaseParent() {
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT, 0f, 1f, value));
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle args) {
        if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS
                .getId() && args != null && isEnabled()) {
            float next = clamp(args.getFloat(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value));
            if (next != value) {
                value = next;
                invalidate();
                if (listener != null) listener.onSliderChanged(this, value, false);
            }
            return true;
        }
        return super.performAccessibilityAction(action, args);
    }

    private static float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}