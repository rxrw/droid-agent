package me.rxrw.droidagent;

import android.util.Log;
import java.util.ArrayList;
import java.util.List;

public class AgentLogger {
    private static final String TAG = "DroidAgent";
    private static final List<String> logs = new ArrayList<>();
    private static final int MAX_LOGS = 200;

    public static void log(String msg) {
        Log.d(TAG, msg);
        synchronized (logs) {
            logs.add(0, msg);
            if (logs.size() > MAX_LOGS) logs.remove(logs.size() - 1);
        }
    }

    public static List<String> getLogs() {
        synchronized (logs) {
            return new ArrayList<>(logs);
        }
    }
}
