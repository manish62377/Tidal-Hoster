package com.tidalhoster.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {
    private TextView statusText;
    private Button toggleBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 96, 48, 48);

        statusText = new TextView(this);
        statusText.setTextSize(18f);
        toggleBtn = new Button(this);

        toggleBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, ServerService.class);
            if (ServerService.isRunning) {
                intent.setAction(ServerService.ACTION_STOP);
                startService(intent);
            } else {
                intent.setAction(ServerService.ACTION_START);
                ContextCompat.startForegroundService(this, intent);
            }
            updateUi();
        });

        root.addView(statusText);
        root.addView(toggleBtn);
        setContentView(root);
        updateUi();
    }

    private void updateUi() {
        if (ServerService.isRunning) {
            statusText.setText("Server LIVE — http://127.0.0.1:" + ServerService.SERVER_PORT);
            toggleBtn.setText("Stop Server");
        } else {
            statusText.setText("Server OFF");
            toggleBtn.setText("Start Server");
        }
    }
}
