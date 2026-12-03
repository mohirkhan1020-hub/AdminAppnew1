package com.example.adminapp.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.adminapp.R;

// Custom circular slider (0 - 360 minutes)
public class CircularSliderView extends View {

    public interface OnProgressChangeListener {
        void onProgressChanged(int minutes);
    }

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();

    private int maxMinutes = 360;
    private int currentMinutes = 120;
    private float strokeWidth = 28f;
    private float thumbRadius = 22f;
    private OnProgressChangeListener listener;

    public CircularSliderView(Context context) {
        super(context);
        init(context);
    }

    public CircularSliderView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CircularSliderView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokeWidth);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.colorDivider));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidth);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(ContextCompat.getColor(context, R.color.colorPrimary));

        thumbPaint.setStyle(Paint.Style.FILL);
        thumbPaint.setColor(ContextCompat.getColor(context, R.color.colorAccent));

        thumbStrokePaint.setStyle(Paint.Style.STROKE);
        thumbStrokePaint.setStrokeWidth(6f);
        thumbStrokePaint.setColor(ContextCompat.getColor(context, R.color.colorSurface));
    }

    public void setMinutes(int minutes) {
        currentMinutes = Math.max(0, Math.min(maxMinutes, minutes));
        invalidate();
        if (listener != null) listener.onProgressChanged(currentMinutes);
    }

    public int getMinutes() {
        return currentMinutes;
    }

    public void setOnProgressChangeListener(OnProgressChangeListener listener) {
        this.listener = listener;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float pad = strokeWidth / 2f + thumbRadius;
        float size = Math.min(w, h);
        float left = (w - size) / 2f + pad;
        float top = (h - size) / 2f + pad;
        float right = left + size - 2 * pad;
        float bottom = top + size - 2 * pad;
        arcBounds.set(left, top, right, bottom);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawArc(arcBounds, 0f, 360f, false, trackPaint);

        float sweepAngle = (currentMinutes / (float) maxMinutes) * 360f;
        canvas.drawArc(arcBounds, -90f, sweepAngle, false, progressPaint);

        double rad = Math.toRadians(-90f + sweepAngle);
        float cx = arcBounds.centerX() + (arcBounds.width() / 2f) * (float) Math.cos(rad);
        float cy = arcBounds.centerY() + (arcBounds.height() / 2f) * (float) Math.sin(rad);

        canvas.drawCircle(cx, cy, thumbRadius, thumbPaint);
        canvas.drawCircle(cx, cy, thumbRadius, thumbStrokePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                updateFromTouch(event.getX(), event.getY());
                return true;
            case MotionEvent.ACTION_MOVE:
                updateFromTouch(event.getX(), event.getY());
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void updateFromTouch(float x, float y) {
        float dx = x - arcBounds.centerX();
        float dy = y - arcBounds.centerY();
        double angle = Math.toDegrees(Math.atan2(dy, dx)) + 90.0;
        if (angle < 0) angle += 360.0;

        // 5-minute step snapping for easier mobile touch
        int rawMinutes = (int) Math.round((angle / 360.0) * maxMinutes);
        int snapped = Math.round(rawMinutes / 5f) * 5;
        setMinutes(snapped);
    }
}
