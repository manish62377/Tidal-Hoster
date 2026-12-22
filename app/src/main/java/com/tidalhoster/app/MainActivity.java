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
            Intent intent = new Intent(this, NodeService.class);
            if (NodeService.isRunning) {
                intent.setAction(NodeService.ACTION_STOP);
                ContextCompat.startForegroundService(this, intent);
            } else {
                intent.setAction(NodeService.ACTION_START);
                ContextCompat.startForegroundService(this, intent);
            }
            updateUi();
        });

        root.addView(statusText);
        root.addView(toggleBtn);
        setContentView(root);
        updateUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUi();
    }

    private void updateUi() {
        if (NodeService.isRunning) {
            statusText.setText("Server LIVE — http://127.0.0.1:" + NodeService.SERVER_PORT);
            toggleBtn.setText("Stop Server");
        } else {
            statusText.setText("Server OFF");
            toggleBtn.setText("Start Server");
        }
    }
}
