package me.rxrw.droidagent;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * 无障碍服务 - UI 操作核心
 * 提供 tap / swipe / input / find 等操作
 */
public class AgentAccessibilityService extends AccessibilityService {

    private static AgentAccessibilityService instance;

    public static AgentAccessibilityService getInstance() {
        return instance;
    }

    @Override
    public void onServiceConnected() {
        instance = this;
        AgentLogger.log("AccessibilityService 已连接");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // 可以在这里监听界面变化
    }

    @Override
    public void onInterrupt() {
        AgentLogger.log("AccessibilityService 中断");
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    // ===== 手势操作 =====

    public boolean tap(float x, float y) {
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, 50);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(stroke)
                .build();
        return dispatchGesture(gesture, null, null);
    }

    public boolean longTap(float x, float y, long duration) {
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, duration);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(stroke)
                .build();
        return dispatchGesture(gesture, null, null);
    }

    public boolean swipe(float x1, float y1, float x2, float y2, long duration) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, duration);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(stroke)
                .build();
        return dispatchGesture(gesture, null, null);
    }

    // ===== 文本输入 =====

    public boolean inputText(String text) {
        // 先试 findFocused
        AccessibilityNodeInfo focused = findFocused();
        if (focused != null) {
            Bundle args = new Bundle();
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            if (focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) return true;
        }
        // 备选：遍历所有窗口找可编辑节点
        for (AccessibilityWindowInfo window : getWindows()) {
            AccessibilityNodeInfo root = window.getRoot();
            if (root == null) continue;
            AccessibilityNodeInfo editable = findEditableNode(root);
            if (editable != null) {
                Bundle args = new Bundle();
                args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
                if (editable.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) return true;
            }
        }
        return false;
    }

    private AccessibilityNodeInfo findEditableNode(AccessibilityNodeInfo node) {
        if (node == null) return null;
        if (node.isEditable()) return node;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            AccessibilityNodeInfo result = findEditableNode(child);
            if (result != null) return result;
        }
        return null;
    }

    public boolean appendText(AccessibilityNodeInfo node, String text) {
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }

    // ===== UI 树操作 =====

    public AccessibilityNodeInfo findFocused() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;
        return root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
    }

    public List<NodeInfo> dumpUiTree() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        List<NodeInfo> result = new ArrayList<>();
        if (root != null) {
            dumpNode(root, result, 0);
            root.recycle();
        }
        return result;
    }

    private void dumpNode(AccessibilityNodeInfo node, List<NodeInfo> result, int depth) {
        if (node == null) return;
        NodeInfo info = new NodeInfo();
        info.depth = depth;
        info.className = node.getClassName() != null ? node.getClassName().toString() : "";
        info.text = node.getText() != null ? node.getText().toString() : "";
        info.contentDesc = node.getContentDescription() != null ? node.getContentDescription().toString() : "";
        info.resourceId = node.getViewIdResourceName() != null ? node.getViewIdResourceName() : "";
        info.clickable = node.isClickable();
        info.editable = node.isEditable();
        info.enabled = node.isEnabled();
        info.checked = node.isChecked();
        android.graphics.Rect bounds = new android.graphics.Rect();
        node.getBoundsInScreen(bounds);
        info.bounds = bounds.toString();
        info.centerX = bounds.centerX();
        info.centerY = bounds.centerY();
        result.add(info);

        for (int i = 0; i < node.getChildCount(); i++) {
            dumpNode(node.getChild(i), result, depth + 1);
        }
    }

    // 按 text 查找节点并点击
    public boolean findAndClick(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(text);
        if (nodes.isEmpty()) return false;
        AccessibilityNodeInfo target = nodes.get(0);
        // 找到可点击的父节点
        while (target != null && !target.isClickable()) {
            target = target.getParent();
        }
        if (target == null) return false;
        return target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    // 按 resourceId 查找节点
    public AccessibilityNodeInfo findById(String resourceId) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(resourceId);
        return nodes.isEmpty() ? null : nodes.get(0);
    }

    // 按 resourceId 点击
    public boolean clickById(String resourceId) {
        AccessibilityNodeInfo node = findById(resourceId);
        if (node == null) return false;
        return node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    // 全局返回
    public boolean pressBack() {
        return performGlobalAction(GLOBAL_ACTION_BACK);
    }

    // 回到桌面
    public boolean pressHome() {
        return performGlobalAction(GLOBAL_ACTION_HOME);
    }

    // 最近任务
    public boolean pressRecents() {
        return performGlobalAction(GLOBAL_ACTION_RECENTS);
    }

    // ===== 数据类 =====
    public static class NodeInfo {
        public int depth;
        public String className;
        public String text;
        public String contentDesc;
        public String resourceId;
        public boolean clickable;
        public boolean editable;
        public boolean enabled;
        public boolean checked;
        public String bounds;
        public int centerX;
        public int centerY;
    }
}
