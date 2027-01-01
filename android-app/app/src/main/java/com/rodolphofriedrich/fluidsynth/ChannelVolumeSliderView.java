package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/** Fader vertical de volume por canal, com escala e tampa metálica. */
public final class ChannelVolumeSliderView extends View {
    public interface Listener {
        void onSliderChanged(ChannelVolumeSliderView slider, float value, boolean tracking);
    }

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint capBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float density;
    private final LinearGradient capGradient;
    private float value = 1f;
    private Listener listener;
    private long lastTapTime;
    private float downY;
    private boolean moved;

    public ChannelVolumeSliderView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        capGradient = new LinearGradient(0f, 0f, 0f, 18f * density,
                new int[]{VisualTheme.FADER_CAP_TOP, VisualTheme.FADER_CAP_MIDDLE,
                        VisualTheme.FADER_CAP_BOTTOM},
                null, Shader.TileMode.CLAMP);
        capPaint.setShader(capGradient);
        trackPaint.setColor(VisualTheme.FADER_TRACK);
        fillPaint.setColor(VisualTheme.FADER_FILL);
        capBorderPaint.setColor(VisualTheme.FADER_CAP_BORDER);
        capBorderPaint.setStyle(Paint.Style.STROKE);
        capBorderPaint.setStrokeWidth(1f * density);
        markerPaint.setColor(VisualTheme.FADER_MARKER);
        markerPaint.setStrokeWidth(1.3f * density);
        tickPaint.setColor(VisualTheme.FADER_TICK);
        tickPaint.setStrokeWidth(.8f * density);
        setClickable(true);
        setFocusable(true);
        setContentDescription("Fader vertical de volume do canal");
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setValue(float value) {
        this.value = ControlValueUtils.clamp01(value);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = Math.round(46f * density);
        int height = Math.round(150f * density);
        setMeasuredDimension(resolveSize(width, widthMeasureSpec),
                resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float centerX = getWidth() / 2f;
        float top = 8f * density;
        float bottom = getHeight() - 8f * density;
        float capWidth = Math.min(getWidth() - 8f * density, 34f * density);
        float capHeight = 16f * density;
        float halfCap = capHeight / 2f;
        float travelTop = top + halfCap;
        float travelBottom = bottom - halfCap;
        float capY = travelBottom - (travelBottom - travelTop) * value;
        float railWidth = 4f * density;

        rect.set(centerX - railWidth / 2f, top, centerX + railWidth / 2f, bottom);
        canvas.drawRoundRect(rect, railWidth, railWidth, trackPaint);
        rect.set(centerX - railWidth / 2f, capY, centerX + railWidth / 2f, bottom);
        canvas.drawRoundRect(rect, railWidth, railWidth, fillPaint);

        for (int i = 0; i <= 10; i++) {
            float y = travelTop + (travelBottom - travelTop) * i / 10f;
            float length = i % 5 == 0 ? 6f : 3f;
            canvas.drawLine(centerX - 15f * density, y,
                    centerX - (15f - length) * density, y, tickPaint);
            canvas.drawLine(centerX + 15f * density, y,
                    centerX + (15f - length) * density, y, tickPaint);
        }

        float left = centerX - capWidth / 2f;
        float right = centerX + capWidth / 2f;
        rect.set(left + density, capY - halfCap + 2f * density,
                right + density, capY + halfCap + 2f * density);
        Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadow.setColor(0x66000000);
        canvas.drawRoundRect(rect, 2f * density, 2f * density, shadow);
        rect.set(left, capY - halfCap, right, capY + halfCap);
        canvas.drawRoundRect(rect, 2f * density, 2f * density, capPaint);
        canvas.drawRoundRect(rect, 2f * density, 2f * density, capBorderPaint);
        canvas.drawLine(left + 5f * density, capY,
                right - 5f * density, capY, markerPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                downY = event.getY();
                moved = false;
                updateFromTouch(event.getY(), true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(event.getY() - downY) > android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop()) moved = true;
                updateFromTouch(event.getY(), true);
                return true;
            case MotionEvent.ACTION_UP:
                long now = android.os.SystemClock.uptimeMillis();
                if (!moved && now - lastTapTime < 320L) {
                    value = 1f;
                    invalidate();
                    if (listener != null) listener.onSliderChanged(this, value, false);
                    lastTapTime = 0L;
                } else {
                    updateFromTouch(event.getY(), false);
                    if (!moved) lastTapTime = now;
                }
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
        float halfCap = 8f * density;
        float top = 8f * density + halfCap;
        float bottom = getHeight() - 8f * density - halfCap;
        float next = ControlValueUtils.clamp01((bottom - y) / Math.max(1f, bottom - top));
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);
        }
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle args) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                && action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId()
                && args != null && isEnabled()) {
            return applyAccessibilityValue(args.getFloat(
                    AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value));
        }
        if (isEnabled() && action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) {
            return applyAccessibilityValue(Math.min(1f, value + 0.05f));
        }
        if (isEnabled() && action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            return applyAccessibilityValue(Math.max(0f, value - 0.05f));
        }
        return super.performAccessibilityAction(action, args);
    }

    private boolean applyAccessibilityValue(float requested) {
        float next = ControlValueUtils.clamp01(requested);
        if (next == value) return true;
        value = next;
        invalidate();
        if (listener != null) listener.onSliderChanged(this, value, false);
        return true;
    }
}
