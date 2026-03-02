package me.rxrw.droidagent;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import com.google.gson.Gson;
import fi.iki.elonen.NanoHTTPD;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * HTTP Server - 接收 Mac 侧指令
 * 端口：7070
 *
 * API:
 *   GET  /ping                   - 心跳
 *   GET  /ui                     - 获取 UI 树
 *   POST /tap      {x,y}         - 点击
 *   POST /long_tap {x,y,ms}      - 长按
 *   POST /swipe    {x1,y1,x2,y2,ms} - 滑动
 *   POST /input    {text}        - 输入文字（聚焦元素）
 *   POST /find_click {text}      - 找文本并点击
 *   POST /click_id  {id}         - 按 resourceId 点击
 *   POST /launch   {package}     - 启动 App
 *   POST /key      {action}      - back/home/recents
 *   GET  /notifications          - 获取通知队列
 *   POST /notifications/clear    - 清空通知队列
 *   GET  /logs                   - 获取日志
 */
public class AgentHttpServer extends NanoHTTPD {

    private static final int PORT = 7070;
    private final Gson gson = new Gson();
    private final Context context;

    public AgentHttpServer(Context context) throws IOException {
        super(PORT);
        this.context = context;
        start(NanoHTTPD.SOCKET_READ_TIMEOUT, false);
        AgentLogger.log("HTTP Server 启动，端口 " + PORT);
    }

    @Override
    public Response serve(IHTTPSession session) {
        String uri = session.getUri();
        Method method = session.getMethod();

        try {
            // 读取 body
            String body = "{}";
            if (Method.POST.equals(method)) {
                Map<String, String> files = new HashMap<>();
                session.parseBody(files);
                AgentLogger.log("files keys=" + files.keySet() + " params=" + session.getParms());
                // NanoHTTPD: JSON body 在 "postData" key，form-urlencoded 在 parms
                if (files.containsKey("postData")) {
                    body = files.get("postData");
                } else if (!session.getParms().isEmpty()) {
                    // form-urlencoded: 第一个 key 可能是整个 json
                    for (Map.Entry<String, String> e : session.getParms().entrySet()) {
                        String k = e.getKey();
                        if (k.startsWith("{")) {
                            body = k;
                            break;
                        }
                    }
                }
                AgentLogger.log("body=" + body);
            }

            return route(method, uri, body);
        } catch (Exception e) {
            return jsonResponse(500, error("内部错误: " + e.getMessage()));
        }
    }

    private Response route(Method method, String uri, String body) {
        AgentLogger.log(method + " " + uri);

        // GET /ping
        if (Method.GET.equals(method) && uri.equals("/ping")) {
            Map<String, Object> r = new HashMap<>();
            r.put("ok", true);
            r.put("accessibility", AgentAccessibilityService.getInstance() != null);
            r.put("notification", AgentNotificationService.getInstance() != null);
            return jsonResponse(200, gson.toJson(r));
        }

        // GET /ui
        if (Method.GET.equals(method) && uri.equals("/ui")) {
            AgentAccessibilityService a11y = AgentAccessibilityService.getInstance();
            if (a11y == null) return jsonResponse(503, error("无障碍服务未启动"));
            return jsonResponse(200, gson.toJson(a11y.dumpUiTree()));
        }

        // POST /tap
        if (Method.POST.equals(method) && uri.equals("/tap")) {
            AgentAccessibilityService a11y = AgentAccessibilityService.getInstance();
            if (a11y == null) return jsonResponse(503, error("无障碍服务未启动"));
            Map<?, ?> params = gson.fromJson(body, Map.class);
            float x = toFloat(params, "x");
            float y = toFloat(params, "y");
            boolean ok = a11y.tap(x, y);
            return jsonResponse(200, result(ok));
        }

        // POST /long_tap
        if (Method.POST.equals(method) && uri.equals("/long_tap")) {
            AgentAccessibilityService a11y = AgentAccessibilityService.getInstance();
            if (a11y == null) return jsonResponse(503, error("无障碍服务未启动"));
            Map<?, ?> params = gson.fromJson(body, Map.class);
            float x = toFloat(params, "x");
            float y = toFloat(params, "y");
            long ms = toLong(params, "ms", 1000);
            boolean ok = a11y.longTap(x, y, ms);
            return jsonResponse(200, result(ok));
        }

        // POST /swipe
        if (Method.POST.equals(method) && uri.equals("/swipe")) {
            AgentAccessibilityService a11y = AgentAccessibilityService.getInstance();
            if (a11y == null) return jsonResponse(503, error("无障碍服务未启动"));
            Map<?, ?> params = gson.fromJson(body, Map.class);
            float x1 = toFloat(params, "x1");
            float y1 = toFloat(params, "y1");
            float x2 = toFloat(params, "x2");
            float y2 = toFloat(params, "y2");
            long ms = toLong(params, "ms", 300);
            boolean ok = a11y.swipe(x1, y1, x2, y2, ms);
            return jsonResponse(200, result(ok));
        }

        // POST /input
        if (Method.POST.equals(method) && uri.equals("/input")) {
            AgentAccessibilityService a11y = AgentAccessibilityService.getInstance();
            if (a11y == null) return jsonResponse(503, error("无障碍服务未启动"));
            Map<?, ?> params = gson.fromJson(body, Map.class);
            String text = toString(params, "text");
            boolean ok = a11y.inputText(text);
            return jsonResponse(200, result(ok));
        }

        // POST /find_click
        if (Method.POST.equals(method) && uri.equals("/find_click")) {
            AgentAccessibilityService a11y = AgentAccessibilityService.getInstance();
            if (a11y == null) return jsonResponse(503, error("无障碍服务未启动"));
            Map<?, ?> params = gson.fromJson(body, Map.class);
            String text = toString(params, "text");
            boolean ok = a11y.findAndClick(text);
            return jsonResponse(200, result(ok));
        }

        // POST /click_id
        if (Method.POST.equals(method) && uri.equals("/click_id")) {
            AgentAccessibilityService a11y = AgentAccessibilityService.getInstance();
            if (a11y == null) return jsonResponse(503, error("无障碍服务未启动"));
            Map<?, ?> params = gson.fromJson(body, Map.class);
            String id = toString(params, "id");
            boolean ok = a11y.clickById(id);
            return jsonResponse(200, result(ok));
        }

        // POST /launch
        if (Method.POST.equals(method) && uri.equals("/launch")) {
            Map<?, ?> params = gson.fromJson(body, Map.class);
            String pkg = toString(params, "package");
            Intent intent = context.getPackageManager().getLaunchIntentForPackage(pkg);
            if (intent == null) return jsonResponse(404, error("找不到 App: " + pkg));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return jsonResponse(200, result(true));
        }

        // POST /key
        if (Method.POST.equals(method) && uri.equals("/key")) {
            AgentAccessibilityService a11y = AgentAccessibilityService.getInstance();
            if (a11y == null) return jsonResponse(503, error("无障碍服务未启动"));
            Map<?, ?> params = gson.fromJson(body, Map.class);
            String action = toString(params, "action");
            boolean ok;
            if ("back".equals(action)) ok = a11y.pressBack();
            else if ("home".equals(action)) ok = a11y.pressHome();
            else if ("recents".equals(action)) ok = a11y.pressRecents();
            else ok = false;
            return jsonResponse(200, result(ok));
        }

        // GET /notifications
        if (Method.GET.equals(method) && uri.equals("/notifications")) {
            return jsonResponse(200, gson.toJson(AgentNotificationService.getQueue()));
        }

        // POST /notifications/clear
        if (Method.POST.equals(method) && uri.equals("/notifications/clear")) {
            AgentNotificationService.clearQueue();
            return jsonResponse(200, result(true));
        }

        // POST /type  {text} - 通过自定义 IME 输入文字（支持中文）
        if (Method.POST.equals(method) && uri.equals("/type")) {
            Map<?, ?> params = gson.fromJson(body, Map.class);
            String text = toString(params, "text");
            AgentInputMethod ime = AgentInputMethod.getInstance();
            if (ime == null) {
                // fallback: 发 broadcast
                Intent intent = new Intent("me.rxrw.droidagent.INPUT");
                intent.putExtra("text", text);
                context.sendBroadcast(intent);
                return jsonResponse(200, result(true));
            }
            ime.commitText(text);
            return jsonResponse(200, result(true));
        }

        // POST /clipboard  {text} - 设置剪贴板并粘贴到当前输入框
        if (Method.POST.equals(method) && uri.equals("/clipboard")) {
            Map<?, ?> params = gson.fromJson(body, Map.class);
            String text = toString(params, "text");
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager)
                        context.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                android.content.ClipData clip = android.content.ClipData.newPlainText("text", text);
                cm.setPrimaryClip(clip);
                // 粘贴到当前聚焦的输入框（遍历所有窗口）
                AgentAccessibilityService a11y = AgentAccessibilityService.getInstance();
                boolean ok = false;
                if (a11y != null) {
                    // 先试 input API
                    ok = a11y.inputText(text);
                    if (!ok) {
                        // 再试 paste
                        android.view.accessibility.AccessibilityNodeInfo focused = a11y.findFocused();
                        if (focused != null) {
                            ok = focused.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_PASTE);
                        }
                    }
                }
                return jsonResponse(200, result(ok));
            } catch (Exception e) {
                return jsonResponse(500, error("剪贴板错误: " + e.getMessage()));
            }
        }

        // GET /logs
        if (Method.GET.equals(method) && uri.equals("/logs")) {
            return jsonResponse(200, gson.toJson(AgentLogger.getLogs()));
        }

        return jsonResponse(404, error("未知接口: " + uri));
    }

    // ===== 辅助方法 =====

    private Response jsonResponse(int status, String json) {
        Response r = newFixedLengthResponse(
                Response.Status.lookup(status),
                "application/json; charset=utf-8",
                json);
        r.addHeader("Access-Control-Allow-Origin", "*");
        return r;
    }

    private String error(String msg) {
        Map<String, String> r = new HashMap<>();
        r.put("error", msg);
        return gson.toJson(r);
    }

    private String result(boolean ok) {
        Map<String, Boolean> r = new HashMap<>();
        r.put("ok", ok);
        return gson.toJson(r);
    }

    private float toFloat(Map<?, ?> m, String key) {
        Object v = m.get(key);
        if (v instanceof Number) return ((Number) v).floatValue();
        return 0f;
    }

    private long toLong(Map<?, ?> m, String key, long def) {
        Object v = m.get(key);
        if (v instanceof Number) return ((Number) v).longValue();
        return def;
    }

    private String toString(Map<?, ?> m, String key) {
        Object v = m.get(key);
        return v != null ? v.toString() : "";
    }
}
