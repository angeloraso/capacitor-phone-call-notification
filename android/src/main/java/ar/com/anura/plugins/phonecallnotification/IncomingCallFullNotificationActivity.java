package ar.com.anura.plugins.phonecallnotification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Outline;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class IncomingCallFullNotificationActivity extends AppCompatActivity {

  public static final String ACTION_DISMISS =
    "ar.com.anura.plugins.phonecallnotification.action.DISMISS_INCOMING_CALL_FULL_SCREEN";
  public static final String EXTRA_SCREEN_WAS_OFF = "screenWasOff";
  public static final String EXTRA_SETTINGS = "settings";

  private static final String TAG = "IncomingCallFullNotificationActivity";

  private boolean receiverRegistered;
  private boolean restoreScreenOnDismiss;

  private final BroadcastReceiver dismissReceiver = new BroadcastReceiver() {
    @Override
    public void onReceive(Context context, Intent intent) {
      if (ACTION_DISMISS.equals(intent.getAction())) {
        dismissIncomingCall();
      }
    }
  };

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    Log.d(TAG, "Phone call full notification activity");

    restoreScreenOnDismiss = savedInstanceState != null
      ? savedInstanceState.getBoolean(EXTRA_SCREEN_WAS_OFF)
      : getIntent().getBooleanExtra(EXTRA_SCREEN_WAS_OFF, false);

    setShowWhenLocked(true);
    setTurnScreenOn(true);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    getWindow().getDecorView().setSystemUiVisibility(
      View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    );

    registerDismissReceiver();
    showIncomingCall(getSettings(getIntent()));
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    restoreScreenOnDismiss = intent.getBooleanExtra(EXTRA_SCREEN_WAS_OFF, false);
    showIncomingCall(getSettings(intent));
  }

  @Override
  protected void onSaveInstanceState(Bundle outState) {
    outState.putBoolean(EXTRA_SCREEN_WAS_OFF, restoreScreenOnDismiss);
    super.onSaveInstanceState(outState);
  }

  @Override
  protected void onDestroy() {
    if (receiverRegistered) {
      unregisterReceiver(dismissReceiver);
      receiverRegistered = false;
    }
    super.onDestroy();
  }

  @Override
  public void onBackPressed() {
    // The incoming call screen can only be dismissed by a call action or by ending the call.
  }

  private void registerDismissReceiver() {
    IntentFilter filter = new IntentFilter(ACTION_DISMISS);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      registerReceiver(dismissReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
    } else {
      registerReceiver(dismissReceiver, filter);
    }
    receiverRegistered = true;
  }

  private IncomingPhoneCallNotificationSettings getSettings(Intent intent) {
    IncomingPhoneCallNotificationSettings settings;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      settings = intent.getSerializableExtra(EXTRA_SETTINGS, IncomingPhoneCallNotificationSettings.class);
    } else {
      settings = (IncomingPhoneCallNotificationSettings) intent.getSerializableExtra(EXTRA_SETTINGS);
    }
    return settings != null ? settings : new IncomingPhoneCallNotificationSettings.Builder().build();
  }

  private void showIncomingCall(IncomingPhoneCallNotificationSettings settings) {
    setContentView(R.layout.incoming_call_full_screen);

    FrameLayout frameLayout = findViewById(R.id.incoming_call_picture_frame);
    ImageView picture = findViewById(R.id.incoming_call_picture);
    View background = findViewById(R.id.incoming_call_full_screen);
    TextView callingName = findViewById(R.id.incoming_call_name);
    TextView callingNumber = findViewById(R.id.incoming_call_number);
    LinearLayout standardActions = findViewById(R.id.incoming_call_standard_actions);
    LinearLayout callWaitingActions = findViewById(R.id.incoming_call_waiting_actions);

    background.setBackgroundColor(parseColor(settings.getFullScreenBackgroundColor()));
    callingName.setTextColor(parseColor(settings.getFullScreenCallingNameColor()));
    callingNumber.setTextColor(parseColor(settings.getFullScreenCallingNumberColor()));
    frameLayout.setOutlineProvider(new ViewOutlineProvider() {
      @Override
      public void getOutline(View view, Outline outline) {
        outline.setOval(0, 0, view.getWidth(), view.getHeight());
      }
    });
    frameLayout.setClipToOutline(true);
    picture.setImageResource(getPictureResId(settings.getPicture()));
    callingName.setText(settings.getCallingName());
    callingNumber.setText(settings.getCallingNumber());

    if (settings.getCallWaiting()) {
      standardActions.setVisibility(View.GONE);
      callWaitingActions.setVisibility(View.VISIBLE);

      configureButton(
        findViewById(R.id.incoming_call_terminate_answer),
        settings.getTerminateAndAnswerButtonText(),
        settings.getTerminateAndAnswerButtonColor(),
        () -> handleAction("terminate", true)
      );
      configureButton(
        findViewById(R.id.incoming_call_waiting_decline),
        settings.getDeclineCallWaitingButtonText(),
        settings.getDeclineCallWaitingButtonColor(),
        () -> handleAction("decline", false)
      );
      configureButton(
        findViewById(R.id.incoming_call_hold_answer),
        settings.getHoldAndAnswerButtonText(),
        settings.getHoldAndAnswerButtonColor(),
        () -> handleAction("answer", true)
      );
    } else {
      standardActions.setVisibility(View.VISIBLE);
      callWaitingActions.setVisibility(View.GONE);

      TextView declineLabel = findViewById(R.id.incoming_call_decline_label);
      TextView answerLabel = findViewById(R.id.incoming_call_answer_label);
      declineLabel.setText(settings.getDeclineButtonText());
      declineLabel.setTextColor(parseColor(settings.getDeclineButtonColor()));
      answerLabel.setText(settings.getAnswerButtonText());
      answerLabel.setTextColor(parseColor(settings.getAnswerButtonColor()));
      IncomingCallSwipeView swipe = findViewById(R.id.incoming_call_swipe);
      swipe.setPhoneIconColors(
        parseColor(settings.getFullScreenPhoneIconColor()),
        parseColor(settings.getFullScreenDeclinePhoneIconColor()),
        parseColor(settings.getFullScreenAnswerPhoneIconColor())
      );
      swipe.configure(
        parseColor(settings.getDeclineButtonColor()),
        parseColor(settings.getAnswerButtonColor()),
        settings.getDeclineButtonText(),
        settings.getAnswerButtonText(),
        () -> handleAction("decline", false),
        () -> handleAction("answer", true)
      );
    }
  }

  private void configureButton(Button button, String text, String color, Runnable action) {
    button.setText(text);
    button.setBackgroundTintList(ColorStateList.valueOf(parseColor(color)));
    button.setOnClickListener(view -> action.run());
  }

  private void handleAction(String response, boolean openApplication) {
    restoreScreenOnDismiss = !openApplication && restoreScreenOnDismiss;
    PhoneCallNotification.dispatchResponse(getApplicationContext(), response);
    IncomingCallNotificationService.stopService(getApplicationContext());

    if (openApplication) {
      openMainActivity();
    } else {
      dismissIncomingCall();
    }
  }

  private void openMainActivity() {
    restoreScreenOnDismiss = false;
    Context context = getApplicationContext();
    Intent mainIntent = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
    if (mainIntent != null) {
      mainIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
      context.startActivity(mainIntent);
      finish();
    } else {
      Log.e(TAG, "Unable to resolve the host application's launcher activity");
      dismissIncomingCall();
    }
  }

  private void dismissIncomingCall() {
    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    if (restoreScreenOnDismiss) {
      setTurnScreenOn(false);
    }
    finish();
  }

  private int getPictureResId(String name) {
    int resId = getResources().getIdentifier(name, "mipmap", getPackageName());
    if (resId == 0) resId = getResources().getIdentifier(name, "drawable", getPackageName());
    if (resId == 0) resId = getApplicationInfo().icon;
    return resId;
  }

  private int parseColor(String color) {
    try {
      return Color.parseColor(color);
    } catch (IllegalArgumentException exception) {
      Log.w(TAG, "Invalid call action color: " + color, exception);
      return Color.GRAY;
    }
  }
}
