package com.example.adminapp.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.adminapp.R;
import com.example.adminapp.adapters.DeviceAdapter;
import com.example.adminapp.utils.AdminViewModel;
import com.example.adminapp.utils.FirebaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.messaging.FirebaseMessaging;

public class DeviceListActivity extends AppCompatActivity {

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView rvDevices;
    private LinearLayout emptyLayout;
    private DeviceAdapter adapter;
    private AdminViewModel viewModel;
    private FirebaseHelper firebaseHelper;

    private final ActivityResultLauncher<String> notifLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {});

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_device_list);

        firebaseHelper = new FirebaseHelper(this);
        swipeRefresh = findViewById(R.id.swipeRefreshDevices);
        rvDevices = findViewById(R.id.rvDevices);
        emptyLayout = findViewById(R.id.emptyDevicesLayout);
        MaterialButton btnAdd = findViewById(R.id.btnAddDevice);
        MaterialButton btnAddEmpty = findViewById(R.id.btnAddDeviceEmpty);
        ImageButton btnSettings = findViewById(R.id.btnGlobalSettings);

        adapter = new DeviceAdapter(device -> {
            Intent intent = new Intent(this, DashboardActivity.class);
            intent.putExtra(DashboardActivity.EXTRA_DEVICE_ID, device.getDeviceId());
            intent.putExtra(DashboardActivity.EXTRA_DEVICE_NAME, device.getDeviceName());
            startActivity(intent);
        });

        rvDevices.setLayoutManager(new LinearLayoutManager(this));
        rvDevices.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(AdminViewModel.class);
        viewModel.getDevices().observe(this, devices -> {
            swipeRefresh.setRefreshing(false);
            if (devices == null || devices.isEmpty()) {
                emptyLayout.setVisibility(View.VISIBLE);
                rvDevices.setVisibility(View.GONE);
            } else {
                emptyLayout.setVisibility(View.GONE);
                rvDevices.setVisibility(View.VISIBLE);
                adapter.setDevices(devices);
            }
        });

        swipeRefresh.setOnRefreshListener(() -> viewModel.refreshDevices());
        btnAdd.setOnClickListener(v -> showAddDeviceChoiceDialog());
        btnAddEmpty.setOnClickListener(v -> showAddDeviceChoiceDialog());
        btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        requestNotifAndSyncFcm();
    }

    private void showAddDeviceChoiceDialog() {
        String[] options = {
                "Connect by Child Gmail / Email",
                "Pair with 6-Digit Code"
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle("Add Child Device")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showConnectByEmailDialog();
                    } else {
                        startActivity(new Intent(this, AddDeviceActivity.class));
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showConnectByEmailDialog() {
        ScrollView scrollView = new ScrollView(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);
        scrollView.addView(container);

        EditText etEmail = new EditText(this);
        etEmail.setHint("Enter Child Email (e.g. name@gmail.com)");
        etEmail.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        container.addView(etEmail);

        TextView tvFoundLabel = new TextView(this);
        tvFoundLabel.setText("Registered Child Accounts (Tap to select):");
        tvFoundLabel.setPadding(0, pad / 2, 0, 8);
        tvFoundLabel.setVisibility(View.GONE);
        container.addView(tvFoundLabel);

        ChipGroup chipGroup = new ChipGroup(this);
        container.addView(chipGroup);

        firebaseHelper.fetchAvailableEmailAccounts(accounts -> {
            if (isFinishing() || isDestroyed() || accounts.isEmpty()) return;
            tvFoundLabel.setVisibility(View.VISIBLE);
            for (FirebaseHelper.EmailChildOption opt : accounts) {
                Chip chip = new Chip(this);
                chip.setText(opt.email + " (" + opt.deviceName + ")");
                chip.setOnClickListener(v -> etEmail.setText(opt.email));
                chipGroup.addView(chip);
            }
        });

        new MaterialAlertDialogBuilder(this)
                .setTitle("Connect by Email")
                .setMessage("Enter the email used on ChildApp, or tap a registered account below:")
                .setView(scrollView)
                .setPositiveButton("Connect", (d, w) -> {
                    String email = etEmail.getText().toString().trim();
                    if (TextUtils.isEmpty(email)) {
                        Toast.makeText(this, "Please enter an email", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    swipeRefresh.setRefreshing(true);
                    firebaseHelper.connectChildByEmail(email, (ok, msgOrDevId) -> {
                        if (isFinishing() || isDestroyed()) return;
                        swipeRefresh.setRefreshing(false);
                        if (ok) {
                            Toast.makeText(this, "Connected successfully!", Toast.LENGTH_SHORT).show();
                            viewModel.refreshDevices();
                        } else {
                            Toast.makeText(this, msgOrDevId, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        swipeRefresh.setRefreshing(true);
        viewModel.refreshDevices();
    }

    private void requestNotifAndSyncFcm() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(
                token -> firebaseHelper.saveFcmToken(token));
    }
}
