package ar.com.anura.plugins.phonecallnotification;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.LinearInterpolator;
import androidx.core.graphics.ColorUtils;

/** A single call control: left declines, right answers, and a tap never confirms. */
public class IncomingCallSwipeView extends View {

  private static final float CONFIRM_FRACTION = 0.75f;
  private static final float[] TADA_SCALES = { 1, 0.9f, 0.9f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1.1f, 1 };
  private static final float[] TADA_ROTATIONS = { 0, -3, -3, 3, -3, 3, -3, 3, -3, 3, 0 };
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path arrow = new Path();
  private final Drawable phone;
  private final float radius;
  private final int touchSlop;
  private ValueAnimator arrowsAnimator;
  private ValueAnimator phoneAnimator;
  private ValueAnimator returnAnimator;
  private float phase;
  private float phoneScale = 1;
  private float phoneRotation;
  private float offset;
  private float downX;
  private float downY;
  private int pointerId = MotionEvent.INVALID_POINTER_ID;
  private int armedDirection;
  private int declineColor;
  private int answerColor;
  private int phoneIconColor;
  private int declinePhoneIconColor;
  private int answerPhoneIconColor;
  private boolean committed;
  private Runnable decline;
  private Runnable answer;
  private String declineText = "";
  private String answerText = "";

  public IncomingCallSwipeView(Context context, AttributeSet attrs) {
    super(context, attrs);
    radius = dp(40);
    touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    phone = context.getDrawable(R.drawable.incoming_call_swipe_phone).mutate();
    setFocusable(true);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
  }

  public void configure(int declineColor, int answerColor, String declineText, String answerText, Runnable decline, Runnable answer) {
    this.declineColor = declineColor;
    this.answerColor = answerColor;
    this.declineText = declineText;
    this.answerText = answerText;
    this.decline = decline;
    this.answer = answer;
    setContentDescription(declineText + " / " + answerText);
    invalidate();
    updateIdleAnimations();
  }

  public void setPhoneIconColors(int idleColor, int declineColor, int answerColor) {
    phoneIconColor = idleColor;
    declinePhoneIconColor = declineColor;
    answerPhoneIconColor = answerColor;
    invalidate();
  }

  private float dp(float value) {
    return value * getResources().getDisplayMetrics().density;
  }

  private float travel() {
    return Math.max(0, getWidth() / 2f - radius - dp(8));
  }

  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    float centerX = getWidth() / 2f;
    float centerY = getHeight() / 2f;
    float trackRadius = dp(28);
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(Color.WHITE);
    canvas.drawRoundRect(dp(8), centerY - trackRadius, getWidth() - dp(8), centerY + trackRadius, trackRadius, trackRadius, paint);
    if (pointerId == MotionEvent.INVALID_POINTER_ID && returnAnimator == null && !committed) {
      drawArrows(canvas, centerX, centerY, -1, declineColor);
      drawArrows(canvas, centerX, centerY, 1, answerColor);
    }
    float progress = travel() > 0 ? Math.min(1, Math.abs(offset) / (travel() * CONFIRM_FRACTION)) : 0;
    int color = ColorUtils.blendARGB(Color.WHITE, offset < 0 ? declineColor : answerColor, progress);
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(color);
    canvas.drawCircle(centerX + offset, centerY, radius, paint);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(dp(2));
    paint.setColor(Color.rgb(95, 99, 104));
    canvas.drawCircle(centerX + offset, centerY, radius - dp(1), paint);
    phone.setTint(offset == 0 ? phoneIconColor : offset < 0 ? declinePhoneIconColor : answerPhoneIconColor);
    int halfIcon = (int) dp(16);
    int x = Math.round(centerX + offset);
    int y = Math.round(centerY);
    phone.setBounds(x - halfIcon, y - halfIcon, x + halfIcon, y + halfIcon);
    int saveCount = canvas.save();
    canvas.rotate(phoneRotation, x, y);
    canvas.scale(phoneScale, phoneScale, x, y);
    phone.draw(canvas);
    canvas.restoreToCount(saveCount);
  }

  private void drawArrows(Canvas canvas, float centerX, float centerY, int direction, int color) {
    float start = radius + dp(18);
    float end = getWidth() / 2f - dp(32);
    if (end <= start) return;
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(dp(3));
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setStrokeJoin(Paint.Join.ROUND);
    for (int i = 0; i < 3; i++) {
      // A pulse travels from the nearest chevron to the farthest on both sides.
      float pulse = Math.max(0, 1 - Math.abs(phase - i * 0.2f - 0.15f) / 0.25f);
      paint.setColor(color);
      paint.setAlpha(Math.round(Color.alpha(color) * (0.2f + 0.8f * pulse)));
      float x = centerX + direction * (start + ((end - start) * i) / 2f);
      arrow.reset();
      arrow.moveTo(x - direction * dp(5), centerY - dp(7));
      arrow.lineTo(x + direction * dp(2), centerY);
      arrow.lineTo(x - direction * dp(5), centerY + dp(7));
      canvas.drawPath(arrow, paint);
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent event) {
    if (committed || !isEnabled()) return false;
    switch (event.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        if (
          travel() <= 0 || Math.hypot(event.getX() - getWidth() / 2f - offset, event.getY() - getHeight() / 2f) > radius + dp(8)
        ) return false;
        cancelReturn();
        downX = event.getX() - offset;
        downY = event.getY();
        pointerId = event.getPointerId(0);
        armedDirection = 0;
        getParent().requestDisallowInterceptTouchEvent(true);
        updateIdleAnimations();
        invalidate();
        return true;
      case MotionEvent.ACTION_MOVE:
      case MotionEvent.ACTION_UP:
        int index = event.findPointerIndex(pointerId);
        if (index < 0) {
          resetGesture();
          return true;
        }
        float x = event.getX(index);
        float y = event.getY(index);
        if (
          (Math.abs(y - downY) > touchSlop && Math.abs(y - downY) > Math.abs(x - downX)) || y < -touchSlop || y > getHeight() + touchSlop
        ) {
          resetGesture();
          return true;
        }
        offset = Math.max(-travel(), Math.min(travel(), x - downX));
        int direction = Math.abs(offset) >= travel() * CONFIRM_FRACTION ? (offset < 0 ? -1 : 1) : 0;
        if (direction != 0 && direction != armedDirection) {
          performHapticFeedback(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY
          );
        }
        armedDirection = direction;
        invalidate();
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
          if (direction != 0) commit(direction);
          else resetGesture();
        }
        return true;
      case MotionEvent.ACTION_POINTER_DOWN:
      case MotionEvent.ACTION_POINTER_UP:
      case MotionEvent.ACTION_CANCEL:
        resetGesture();
        return true;
      default:
        return pointerId != MotionEvent.INVALID_POINTER_ID;
    }
  }

  private void commit(int direction) {
    if (committed || decline == null || answer == null) return;
    committed = true;
    pointerId = MotionEvent.INVALID_POINTER_ID;
    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
    cancelReturn();
    updateIdleAnimations();
    invalidate();
    (direction < 0 ? decline : answer).run();
  }

  private void resetGesture() {
    pointerId = MotionEvent.INVALID_POINTER_ID;
    armedDirection = 0;
    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
    cancelReturn();
    if (offset != 0 && isAttachedToWindow() && isShown() && hasWindowFocus()) {
      returnAnimator = ValueAnimator.ofFloat(offset, 0);
      returnAnimator.setDuration(200);
      returnAnimator.addUpdateListener((animation) -> {
        offset = (float) animation.getAnimatedValue();
        invalidate();
        if (animation.getAnimatedFraction() == 1f) {
          returnAnimator = null;
          updateIdleAnimations();
        }
      });
      returnAnimator.start();
    } else {
      offset = 0;
    }
    updateIdleAnimations();
    invalidate();
  }

  private void cancelReturn() {
    if (returnAnimator != null) {
      returnAnimator.cancel();
      returnAnimator = null;
    }
  }

  private void updateIdleAnimations() {
    boolean animate =
      isAttachedToWindow() &&
      isShown() &&
      getWindowVisibility() == VISIBLE &&
      hasWindowFocus() &&
      ValueAnimator.areAnimatorsEnabled() &&
      pointerId == MotionEvent.INVALID_POINTER_ID &&
      returnAnimator == null &&
      !committed &&
      answer != null;
    if (animate && arrowsAnimator == null) {
      arrowsAnimator = ValueAnimator.ofFloat(0, 1);
      arrowsAnimator.setDuration(1600);
      arrowsAnimator.setRepeatCount(ValueAnimator.INFINITE);
      arrowsAnimator.setInterpolator(new LinearInterpolator());
      arrowsAnimator.addUpdateListener((animation) -> {
        phase = (float) animation.getAnimatedValue();
        invalidate();
      });
      arrowsAnimator.start();
    } else if (!animate && arrowsAnimator != null) {
      arrowsAnimator.cancel();
      arrowsAnimator = null;
    }
    if (animate && phoneAnimator == null) {
      phoneAnimator = ValueAnimator.ofFloat(0, 1);
      phoneAnimator.setDuration(2000);
      phoneAnimator.setRepeatCount(ValueAnimator.INFINITE);
      phoneAnimator.setInterpolator(new LinearInterpolator());
      phoneAnimator.addUpdateListener((animation) -> {
        // The first second performs tada; the second holds the phone still.
        float frame = Math.min(10, (float) animation.getAnimatedValue() * 20);
        int index = Math.min(9, (int) frame);
        float fraction = frame - index;
        phoneScale = TADA_SCALES[index] + (TADA_SCALES[index + 1] - TADA_SCALES[index]) * fraction;
        phoneRotation = TADA_ROTATIONS[index] + (TADA_ROTATIONS[index + 1] - TADA_ROTATIONS[index]) * fraction;
        invalidate();
      });
      phoneAnimator.start();
    } else if (!animate) {
      stopPhoneAnimation();
    }
  }

  private void stopPhoneAnimation() {
    if (phoneAnimator != null) {
      phoneAnimator.cancel();
      phoneAnimator = null;
    }
    phoneScale = 1;
    phoneRotation = 0;
    invalidate();
  }

  @Override
  public void onWindowFocusChanged(boolean hasWindowFocus) {
    super.onWindowFocusChanged(hasWindowFocus);
    if (!hasWindowFocus) resetGesture();
    updateIdleAnimations();
  }

  @Override
  public void onVisibilityAggregated(boolean isVisible) {
    super.onVisibilityAggregated(isVisible);
    if (!isVisible) resetGesture();
    updateIdleAnimations();
  }

  @Override
  protected void onDetachedFromWindow() {
    cancelReturn();
    stopPhoneAnimation();
    if (arrowsAnimator != null) {
      arrowsAnimator.cancel();
      arrowsAnimator = null;
    }
    pointerId = MotionEvent.INVALID_POINTER_ID;
    offset = 0;
    super.onDetachedFromWindow();
  }

  @Override
  public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
    super.onInitializeAccessibilityNodeInfo(info);
    if (!committed) {
      info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, declineText));
      info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, answerText));
    }
  }

  @Override
  public boolean performAccessibilityAction(int action, Bundle arguments) {
    if (
      !committed &&
      isEnabled() &&
      (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD || action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
    ) {
      commit(action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD ? -1 : 1);
      return true;
    }
    return super.performAccessibilityAction(action, arguments);
  }
}
