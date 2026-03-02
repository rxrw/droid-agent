package me.rxrw.droidagent;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * 前台服务 - 保活 HTTP Server
 */
public class AgentService extends Service {

    private static final String CHANNEL_ID = "droid_agent";
    private AgentHttpServer server;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createNotificationChannel();
        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("DroidAgent")
                .setContentText("HTTP Server 运行中 :7070")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        startForeground(1, notification);

        try {
            if (server == null) {
                server = new AgentHttpServer(this);
            }
        } catch (Exception e) {
            AgentLogger.log("HTTP Server 启动失败: " + e.getMessage());
        }

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (server != null) {
            server.stop();
            server = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "DroidAgent 服务", NotificationManager.IMPORTANCE_LOW);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(channel);
    }
}
