package ar.com.anura.plugins.phonecallnotification;

import android.os.Bundle;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;

public class IncomingCallFullNotificationActivity extends AppCompatActivity {

  private static final String TAG = "IncomingCallFullNotificationActivity";

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    Log.d(TAG, "Phone call full notification activity");

    setShowWhenLocked(true);
    setTurnScreenOn(true);

    Log.d(TAG, "Finish activity");
    finish();
  }
}
