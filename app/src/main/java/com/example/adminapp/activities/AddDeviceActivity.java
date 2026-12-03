package com.example.adminapp.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.adminapp.R;
import com.example.adminapp.utils.FirebaseHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

public class AddDeviceActivity extends AppCompatActivity {

    private TextView tvLinkCode, tvCountdown, tvWaitingStatus;
    private MaterialButton btnCopyCode, btnRegenerate;
    private ProgressBar progressWaiting;

    private FirebaseHelper firebaseHelper;
    private CountDownTimer countDownTimer;
    private ValueEventListener linkedListener;
    private String activeDeviceId = "";
    private String activeCode = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_device);

        firebaseHelper = new FirebaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarAddDevice);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvLinkCode = findViewById(R.id.tvLinkCode);
        tvCountdown = findViewById(R.id.tvCountdown);
        tvWaitingStatus = findViewById(R.id.tvWaitingStatus);
        btnCopyCode = findViewById(R.id.btnCopyCode);
        btnRegenerate = findViewById(R.id.btnRegenerate);
        progressWaiting = findViewById(R.id.progressWaiting);

        btnCopyCode.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && !activeCode.isEmpty()) {
                cm.setPrimaryClip(ClipData.newPlainText("Link Code", activeCode));
                Toast.makeText(this, R.string.msg_code_copied, Toast.LENGTH_SHORT).show();
            }
        });

        btnRegenerate.setOnClickListener(v -> startNewPairingSession());
        startNewPairingSession();
    }

    private void startNewPairingSession() {
        cleanupListeners();
        btnRegenerate.setVisibility(View.GONE);
        progressWaiting.setVisibility(View.VISIBLE);
        tvWaitingStatus.setText(R.string.waiting_for_child);

        firebaseHelper.generateLinkCode(new FirebaseHelper.LinkCodeCallback() {
            @Override
            public void onCodeGenerated(String code, String deviceId) {
                if (isFinishing() || isDestroyed()) return;
                activeCode = code;
                activeDeviceId = deviceId;
                tvLinkCode.setText(code);
                startCountdown();
                listenForChildLink(deviceId);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(AddDeviceActivity.this, message, Toast.LENGTH_LONG).show();
                btnRegenerate.setVisibility(View.VISIBLE);
                progressWaiting.setVisibility(View.GONE);
            }
        });
    }

    private void startCountdown() {
        if (countDownTimer != null) countDownTimer.cancel();
        countDownTimer = new CountDownTimer(120_000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                tvCountdown.setText(getString(R.string.countdown_format, millisUntilFinished / 1000L));
            }

            @Override
            public void onFinish() {
                tvCountdown.setText(R.string.code_expired);
                btnRegenerate.setVisibility(View.VISIBLE);
                progressWaiting.setVisibility(View.GONE);
            }
        }.start();
    }

    private void listenForChildLink(String deviceId) {
        linkedListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (Boolean.TRUE.equals(snapshot.getValue(Boolean.class))) {
                    cleanupListeners();
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(AddDeviceActivity.this, R.string.msg_child_linked, Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(AddDeviceActivity.this, DashboardActivity.class);
                    intent.putExtra(DashboardActivity.EXTRA_DEVICE_ID, deviceId);
                    intent.putExtra(DashboardActivity.EXTRA_DEVICE_NAME, "Child Device");
                    startActivity(intent);
                    finish();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        firebaseHelper.listenForDeviceLinked(deviceId, linkedListener);
    }

    private void cleanupListeners() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        if (linkedListener != null && !activeDeviceId.isEmpty()) {
            firebaseHelper.removeDeviceLinkedListener(activeDeviceId, linkedListener);
            linkedListener = null;
        }
    }

    @Override
    protected void onDestroy() {
        cleanupListeners();
        super.onDestroy();
    }
}
