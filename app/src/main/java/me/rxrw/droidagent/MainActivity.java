package me.rxrw.droidagent;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView tvInfo, tvLog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvInfo = findViewById(R.id.tv_info);
        tvLog = findViewById(R.id.tv_log);

        Button btnStart = findViewById(R.id.btn_start);
        Button btnA11y = findViewById(R.id.btn_accessibility);
        Button btnNotif = findViewById(R.id.btn_notification);

        btnStart.setOnClickListener(v -> {
            Intent service = new Intent(this, AgentService.class);
            startForegroundService(service);
            updateStatus();
        });

        btnA11y.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        });

        btnNotif.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        });

        updateStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        boolean a11y = isAccessibilityEnabled();
        boolean notif = AgentNotificationService.getInstance() != null;
        String ip = getLocalIp();

        tvInfo.setText(
                "HTTP Server: " + ip + ":7070\n" +
                "无障碍服务: " + (a11y ? "✓ 已启用" : "✗ 未启用") + "\n" +
                "通知监听: " + (notif ? "✓ 已启用" : "✗ 未启用")
        );

        List<String> logs = AgentLogger.getLogs();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(10, logs.size()); i++) {
            sb.append(logs.get(i)).append("\n");
        }
        tvLog.setText(sb.toString());
    }

    private boolean isAccessibilityEnabled() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
        List<AccessibilityServiceInfo> enabled = am.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
        for (AccessibilityServiceInfo info : enabled) {
            if (info.getId().contains(getPackageName())) return true;
        }
        return false;
    }

    private String getLocalIp() {
        try {
            java.util.Enumeration<java.net.NetworkInterface> interfaces =
                    java.net.NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                java.net.NetworkInterface iface = interfaces.nextElement();
                java.util.Enumeration<java.net.InetAddress> addrs = iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    java.net.InetAddress addr = addrs.nextElement();
                    if (!addr.isLoopbackAddress() && addr instanceof java.net.Inet4Address) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return "?";
    }
}
