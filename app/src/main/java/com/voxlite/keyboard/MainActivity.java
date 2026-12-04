package com.voxlite.keyboard;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQUEST_MICROPHONE = 401;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
    }

    private void buildScreen() {
        int pad = dp(22);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(pad, pad, pad, pad);
        page.setBackgroundColor(0xFFF4F5F8);
        page.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("VoxLite Keyboard");
        title.setTextColor(0xFF202431);
        title.setTextSize(29);
        title.setTypeface(null, 1);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Simple Hindi + English voice typing");
        subtitle.setTextColor(0xFF636B7A);
        subtitle.setTextSize(16);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.bottomMargin = dp(28);
        page.addView(subtitle, subtitleParams);

        TextView steps = new TextView(this);
        steps.setText(
            "1. Allow microphone access.\n\n" +
            "2. Enable VoxLite in Android keyboard settings.\n\n" +
            "3. Select VoxLite as your current keyboard.\n\n" +
            "4. Open any app, tap a text box, and use the round microphone button.\n\n" +
            "The keyboard includes English letters, Hindi letters, numbers, common symbols, and clipboard controls."
        );
        steps.setTextColor(0xFF333947);
        steps.setTextSize(15);
        steps.setLineSpacing(dp(3), 1.0f);
        LinearLayout.LayoutParams stepsParams = new LinearLayout.LayoutParams(-1, -2);
        stepsParams.bottomMargin = dp(28);
        page.addView(steps, stepsParams);

        Button permission = makeButton("1  Allow microphone");
        permission.setOnClickListener(v -> requestMicrophone());
        page.addView(permission, buttonParams());

        Button enable = makeButton("2  Enable VoxLite keyboard");
        enable.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
            } catch (Exception e) {
                Toast.makeText(this, "Open Android Settings > Languages & input > On-screen keyboard", Toast.LENGTH_LONG).show();
            }
        });
        page.addView(enable, buttonParams());

        Button select = makeButton("3  Select VoxLite keyboard");
        select.setOnClickListener(v -> {
            InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (manager != null) manager.showInputMethodPicker();
        });
        page.addView(select, buttonParams());

        TextView note = new TextView(this);
        note.setText("Voice typing uses the speech recognition service installed on your phone. Internet may be required unless that service has Hindi/English offline language packs installed. VoxLite does not include a large speech model.");
        note.setTextColor(0xFF727987);
        note.setTextSize(12);
        LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(-1, -2);
        noteParams.topMargin = dp(20);
        page.addView(note, noteParams);

        setContentView(page);
    }

    private void requestMicrophone() {
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_MICROPHONE);
        } else {
            Toast.makeText(this, "Microphone permission is already allowed.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_MICROPHONE) {
            String message = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED
                ? "Microphone permission granted."
                : "Microphone permission is needed for voice typing.";
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(14);
        button.setAllCaps(false);
        return button;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(52));
        params.bottomMargin = dp(10);
        return params;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
