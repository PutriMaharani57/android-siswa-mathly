package appmathly.quiz;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

import androidx.appcompat.widget.AppCompatImageView;

public class ZoomImageView extends AppCompatImageView {

    private Matrix matrix = new Matrix();
    private Matrix savedMatrix = new Matrix();

    private ScaleGestureDetector scaleDetector;

    private float minScale = 1.0f;
    private float maxScale = 4.0f;
    private float currentScale = 1.0f;

    private float lastX;
    private float lastY;

    private static final int NONE = 0;
    private static final int DRAG = 1;
    private int mode = NONE;

    public ZoomImageView(Context context) {
        super(context);
        init(context);
    }

    public ZoomImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ZoomImageView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        setScaleType(ScaleType.MATRIX);
        scaleDetector = new ScaleGestureDetector(context, new ScaleListener());
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fitImageToView();
    }

    private void fitImageToView() {
        if (getDrawable() == null) return;

        float viewWidth = getWidth();
        float viewHeight = getHeight();

        float drawableWidth = getDrawable().getIntrinsicWidth();
        float drawableHeight = getDrawable().getIntrinsicHeight();

        if (viewWidth == 0 || viewHeight == 0 || drawableWidth == 0 || drawableHeight == 0) {
            return;
        }

        matrix.reset();

        float scale = Math.min(viewWidth / drawableWidth, viewHeight / drawableHeight);

        float dx = (viewWidth - drawableWidth * scale) / 2f;
        float dy = (viewHeight - drawableHeight * scale) / 2f;

        matrix.postScale(scale, scale);
        matrix.postTranslate(dx, dy);

        currentScale = 1.0f;
        setImageMatrix(matrix);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                savedMatrix.set(matrix);
                lastX = event.getX();
                lastY = event.getY();
                mode = DRAG;
                getParent().requestDisallowInterceptTouchEvent(true);
                break;

            case MotionEvent.ACTION_MOVE:
                if (mode == DRAG && currentScale > minScale) {
                    float dx = event.getX() - lastX;
                    float dy = event.getY() - lastY;

                    matrix.postTranslate(dx, dy);
                    fixTranslation();

                    setImageMatrix(matrix);

                    lastX = event.getX();
                    lastY = event.getY();

                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                mode = NONE;

                if (currentScale <= minScale) {
                    fitImageToView();
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                break;
        }

        return true;
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            float scaleFactor = detector.getScaleFactor();

            float newScale = currentScale * scaleFactor;

            if (newScale > maxScale) {
                scaleFactor = maxScale / currentScale;
                currentScale = maxScale;
            } else if (newScale < minScale) {
                scaleFactor = minScale / currentScale;
                currentScale = minScale;
            } else {
                currentScale = newScale;
            }

            matrix.postScale(scaleFactor, scaleFactor, detector.getFocusX(), detector.getFocusY());
            fixTranslation();
            setImageMatrix(matrix);

            return true;
        }
    }

    private void fixTranslation() {
        RectF rect = getMatrixRect();

        float deltaX = 0;
        float deltaY = 0;

        float viewWidth = getWidth();
        float viewHeight = getHeight();

        if (rect.width() <= viewWidth) {
            deltaX = viewWidth / 2f - rect.centerX();
        } else {
            if (rect.left > 0) {
                deltaX = -rect.left;
            } else if (rect.right < viewWidth) {
                deltaX = viewWidth - rect.right;
            }
        }

        if (rect.height() <= viewHeight) {
            deltaY = viewHeight / 2f - rect.centerY();
        } else {
            if (rect.top > 0) {
                deltaY = -rect.top;
            } else if (rect.bottom < viewHeight) {
                deltaY = viewHeight - rect.bottom;
            }
        }

        matrix.postTranslate(deltaX, deltaY);
    }

    private RectF getMatrixRect() {
        RectF rect = new RectF();

        if (getDrawable() != null) {
            rect.set(0, 0,
                    getDrawable().getIntrinsicWidth(),
                    getDrawable().getIntrinsicHeight());
            matrix.mapRect(rect);
        }

        return rect;
    }
}