package me.rxrw.droidagent;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.List;

/**
 * 通知监听服务
 * 捕获所有 App 通知，存队列供 HTTP API 取
 */
public class AgentNotificationService extends NotificationListenerService {

    private static AgentNotificationService instance;
    private static final List<NotificationInfo> queue = new ArrayList<>();
    private static final int MAX_QUEUE = 100;

    public static AgentNotificationService getInstance() {
        return instance;
    }

    @Override
    public void onListenerConnected() {
        instance = this;
        AgentLogger.log("NotificationService 已连接");
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        NotificationInfo info = new NotificationInfo();
        info.packageName = sbn.getPackageName();
        info.id = sbn.getId();
        info.postTime = sbn.getPostTime();
        android.app.Notification n = sbn.getNotification();
        if (n.extras != null) {
            CharSequence title = n.extras.getCharSequence(android.app.Notification.EXTRA_TITLE);
            CharSequence text = n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT);
            info.title = title != null ? title.toString() : "";
            info.text = text != null ? text.toString() : "";
        }
        synchronized (queue) {
            queue.add(0, info); // 最新的在前
            if (queue.size() > MAX_QUEUE) queue.remove(queue.size() - 1);
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        // 可扩展
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    public static List<NotificationInfo> getQueue() {
        synchronized (queue) {
            return new ArrayList<>(queue);
        }
    }

    public static void clearQueue() {
        synchronized (queue) {
            queue.clear();
        }
    }

    public static class NotificationInfo {
        public String packageName;
        public int id;
        public long postTime;
        public String title;
        public String text;
    }
}
