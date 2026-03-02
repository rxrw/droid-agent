package me.rxrw.droidagent;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.inputmethodservice.InputMethodService;
import android.view.inputmethod.InputConnection;
import android.view.View;
import android.widget.LinearLayout;

/**
 * 自定义输入法 - 通过 broadcast 接收文字输入
 * 用法: adb shell am broadcast -a me.rxrw.droidagent.INPUT -e text "要输入的文字"
 */
public class AgentInputMethod extends InputMethodService {

    private static AgentInputMethod instance;
    private BroadcastReceiver receiver;

    public static AgentInputMethod getInstance() {
        return instance;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        AgentLogger.log("AgentInputMethod 启动");

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String text = intent.getStringExtra("text");
                if (text != null && !text.isEmpty()) {
                    commitText(text);
                }
                String action = intent.getStringExtra("action");
                if ("clear".equals(action)) {
                    clearText();
                }
            }
        };
        IntentFilter filter = new IntentFilter("me.rxrw.droidagent.INPUT");
        registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
    }

    @Override
    public View onCreateInputView() {
        // 返回一个极简的空视图（键盘区域）
        LinearLayout layout = new LinearLayout(this);
        layout.setMinimumHeight(1);
        return layout;
    }

    public void commitText(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(text, 1);
            AgentLogger.log("commitText: " + text.substring(0, Math.min(20, text.length())));
        }
    }

    public void clearText() {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            // 选全部然后删
            ic.performContextMenuAction(android.R.id.selectAll);
            ic.commitText("", 1);
        }
    }

    @Override
    public void onDestroy() {
        if (receiver != null) {
            unregisterReceiver(receiver);
        }
        instance = null;
        super.onDestroy();
    }
}
