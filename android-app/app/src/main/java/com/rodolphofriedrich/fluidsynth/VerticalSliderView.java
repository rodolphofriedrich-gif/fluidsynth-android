package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/** Slider vertical com fader retangular inspirado nos controles do CS-80. */
public final class VerticalSliderView extends View {
    public interface Listener {
        void onSliderChanged(VerticalSliderView slider, float value, boolean tracking);
    }

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint capBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ridgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int[] CAP_GRADIENT_COLORS = {
            VisualTheme.FADER_CAP_TOP,
            VisualTheme.FADER_CAP_MIDDLE,
            VisualTheme.FADER_CAP_BOTTOM
    };
    private static final int[] RIDGE_OFFSETS = {-5, 5};
    private final RectF rect = new RectF();
    private final Matrix capShaderMatrix = new Matrix();
    private final float density;
    private final LinearGradient capGradient;
    private float value;
    private Listener listener;
    private float downX;
    private float downY;
    private float downValue;
    private boolean dragging;

    public VerticalSliderView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        capGradient = new LinearGradient(0f, 0f, 0f, 19f * density,
                CAP_GRADIENT_COLORS, null, Shader.TileMode.CLAMP);
        capPaint.setShader(capGradient);

        trackPaint.setColor(VisualTheme.FADER_TRACK);
        trackPaint.setStyle(Paint.Style.FILL);

        fillPaint.setColor(VisualTheme.FADER_FILL);
        fillPaint.setStyle(Paint.Style.FILL);

        capPaint.setStyle(Paint.Style.FILL);
        capBorderPaint.setColor(VisualTheme.FADER_CAP_BORDER);
        capBorderPaint.setStyle(Paint.Style.STROKE);
        capBorderPaint.setStrokeWidth(1f * density);

        markerPaint.setColor(VisualTheme.FADER_MARKER);
        markerPaint.setStyle(Paint.Style.STROKE);
        markerPaint.setStrokeWidth(1.35f * density);
        markerPaint.setStrokeCap(Paint.Cap.SQUARE);

        ridgePaint.setColor(VisualTheme.FADER_RIDGE);
        ridgePaint.setStyle(Paint.Style.STROKE);
        ridgePaint.setStrokeWidth(0.8f * density);

        shadowPaint.setColor(VisualTheme.FADER_SHADOW);
        shadowPaint.setStyle(Paint.Style.FILL);

        tickPaint.setColor(VisualTheme.FADER_TICK);
        tickPaint.setStrokeWidth(0.8f * density);

        setClickable(true);
        setFocusable(true);
        setContentDescription("Controle deslizante vertical");
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setValue(float value) {
        this.value = ControlValueUtils.clamp01(value);
        invalidate();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setAlpha(enabled ? 1f : .4f);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = Math.round(48f * density);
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
        float capWidth = 38f * density;
        float capHeight = 19f * density;
        float halfCapHeight = capHeight / 2f;
        float railWidth = 5f * density;
        float travelTop = top + halfCapHeight;
        float travelBottom = bottom - halfCapHeight;
        float capY = travelBottom - (travelBottom - travelTop) * value;

        // Sulco escuro e preenchimento âmbar do percurso.
        rect.set(centerX - railWidth / 2f, top, centerX + railWidth / 2f, bottom);
        canvas.drawRoundRect(rect, railWidth / 2f, railWidth / 2f, trackPaint);
        float visibleFillTop = Math.min(capY, bottom - 4f * density);
        rect.set(centerX - railWidth / 2f, visibleFillTop,
                centerX + railWidth / 2f, bottom);
        canvas.drawRoundRect(rect, railWidth / 2f, railWidth / 2f, fillPaint);

        // Escala discreta nas laterais do trilho.
        for (int i = 0; i <= 10; i++) {
            float y = travelTop + (travelBottom - travelTop) * i / 10f;
            float tickLength = (i % 5 == 0) ? 5f : 3f;
            canvas.drawLine(centerX - 10f * density, y,
                    centerX - (10f - tickLength) * density, y, tickPaint);
            canvas.drawLine(centerX + 10f * density, y,
                    centerX + (10f - tickLength) * density, y, tickPaint);
        }

        float left = centerX - capWidth / 2f;
        float right = centerX + capWidth / 2f;
        float capTop = capY - halfCapHeight;
        float capBottom = capY + halfCapHeight;

        // Sombra curta sob a tampa para destacar o relevo.
        rect.set(left + 1f * density, capTop + 2.2f * density,
                right + 1f * density, capBottom + 2.2f * density);
        canvas.drawRoundRect(rect, 2.5f * density, 2.5f * density, shadowPaint);

        // Tampa retangular fosca, com gradiente vertical sutil.
        rect.set(left, capTop, right, capBottom);
        capShaderMatrix.setTranslate(0f, capTop);
        capGradient.setLocalMatrix(capShaderMatrix);
        canvas.drawRoundRect(rect, 2.5f * density, 2.5f * density, capPaint);
        canvas.drawRoundRect(rect, 2.5f * density, 2.5f * density, capBorderPaint);

        // Linha central clara: referência exata da posição do fader.
        canvas.drawLine(left + 5f * density, capY,
                right - 5f * density, capY, markerPaint);

        // Duas estrias discretas acima e abaixo da linha central.
        float ridgeInset = 7f * density;
        for (int offset : RIDGE_OFFSETS) {
            float y = capY + offset * density;
            canvas.drawLine(left + ridgeInset, y, right - ridgeInset, y, ridgePaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;
        float halfCapHeight = 9.5f * density;
        float top = 7f * density + halfCapHeight;
        float bottom = getHeight() - 7f * density - halfCapHeight;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                // Toda a área do controle aceita o início do gesto. Exigir que o
                // toque comece sobre a tampa tornava o fader praticamente inacessível.
                downX = event.getX();
                downY = event.getY();
                downValue = value;
                dragging = false;
                // O gesto iniciado dentro do fader pertence ao controle; assim o
                // ScrollView não captura o arrasto vertical antes do primeiro MOVE.
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getX() - downX;
                float dy = event.getY() - downY;
                float slop = android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop();
                if (!dragging && Math.abs(dy) > slop && Math.abs(dy) > Math.abs(dx) * 1.15f) {
                    dragging = true;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) updateFromTouch(event.getY(), true);
                return true;
            }
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    updateFromTouch(event.getY(), false);
                } else {
                    value = downValue;
                    invalidate();
                    performClick();
                }
                releaseParent();
                dragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging && listener != null) listener.onSliderChanged(this, value, false);
                releaseParent();
                dragging = false;
                return true;
            default:
                return true;
        }
    }

    private void updateFromTouch(float y, boolean tracking) {
        float halfCapHeight = 9.5f * density;
        float top = 7f * density + halfCapHeight;
        float bottom = getHeight() - 7f * density - halfCapHeight;
        float next = ControlValueUtils.clamp01(1f - (y - top) / Math.max(1f, bottom - top));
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
        // API 23 has no ACTION_SET_PROGRESS; expose equivalent coarse adjustment
        // through the long-standing scroll actions instead.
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
