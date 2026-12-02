package com.litemusic.app.assist

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * 免费听助手：在官方网易云音乐 App 内自动完成「看广告领免费听」流程。
 *
 * 权益由网易服务端按账号发放（广告 SDK 在官方 App 内回调），因此自动化必须发生在
 * 官方 App 里；本服务只做界面点击，不碰任何网络接口。领到时长后，云声用同一账号
 * 的 Cookie 请求播放地址，服务端会按权益返回完整歌曲。
 *
 * 状态机：
 *  IDLE        —— 官方 App 界面上出现入口文案时点击，进入 WATCHING_AD
 *  WATCHING_AD —— 广告倒计时期间不动作；出现「领取/跳过/关闭」时点击，进入 COOLDOWN
 *  COOLDOWN    —— 冷却数秒防止重复点击，回到 IDLE
 */
class AdWatchAccessibilityService : AccessibilityService() {

    private enum class Phase { IDLE, WATCHING_AD, COOLDOWN }

    @Volatile
    private var phase = Phase.IDLE

    @Volatile
    private var phaseSinceMs = 0L

    private var lastClickMs = 0L

    override fun onServiceConnected() {
        serviceInfo = AccessibilityServiceInfo().apply {
            packageNames = arrayOf(NETEASE_PACKAGE)
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                AccessibilityEvent.TYPE_VIEW_CLICKED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            notificationTimeout = 200
        }
        phase = Phase.IDLE
    }

    override fun onUnbind(intent: Intent?): Boolean {
        phase = Phase.IDLE
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        // 系统无障碍开关就是总开关，服务收到事件即处于启用状态。
        val pkg = event.packageName?.toString() ?: return
        if (pkg != NETEASE_PACKAGE) return

        val root = rootInActiveWindow ?: return
        val now = SystemClock.elapsedRealtime()

        when (phase) {
            Phase.IDLE -> {
                // 广告冷却结束后允许再次触发；入口文案出现即点击。
                val entry = root.firstClickableNode(ENTRY_PATTERNS) ?: return
                if (now - lastClickMs < CLICK_COOLDOWN_MS) return
                lastClickMs = now
                phase = Phase.WATCHING_AD
                phaseSinceMs = now
                entry.clickNode()
            }
            Phase.WATCHING_AD -> {
                val elapsed = now - phaseSinceMs
                // 广告必须真的播一段时间，提前出现「跳过」也不点，否则权益不下发。
                if (elapsed < MIN_AD_WATCH_MS) return
                val actionable = root.firstClickableNode(AD_CLOSE_PATTERNS) ?: return
                lastClickMs = now
                phase = Phase.COOLDOWN
                phaseSinceMs = now
                actionable.clickNode()
            }
            Phase.COOLDOWN -> {
                if (now - phaseSinceMs > REARM_COOLDOWN_MS) {
                    phase = Phase.IDLE
                    phaseSinceMs = now
                }
            }
        }
    }

    override fun onInterrupt() = Unit

    private fun AccessibilityNodeInfo.firstClickableNode(
        patterns: List<Regex>,
    ): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(this)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODE_VISITS) {
            visited++
            val node = queue.removeFirstOrNull() ?: continue
            val texts = buildList {
                node.text?.let { add(it.toString()) }
                node.contentDescription?.let { add(it.toString()) }
            }
            val matched = texts.any { text -> patterns.any { it.containsMatchIn(text) } }
            if (matched && (node.isClickable || node.isFocusable)) return node
            if (matched) {
                // 文案所在节点不可点时，向上找可点击的父节点。
                var parent = node.parent
                var hops = 0
                while (parent != null && hops < 5) {
                    if (parent.isClickable) return parent
                    parent = parent.parent
                    hops++
                }
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun AccessibilityNodeInfo.clickNode() {
        if (isClickable) {
            performAction(AccessibilityNodeInfo.ACTION_CLICK)
            return
        }
        // 节点不可点时按中心坐标补一次点击手势。
        val rect = android.graphics.Rect().also { getBoundsInScreen(it) }
        val path = android.graphics.Path().apply { moveTo(rect.exactCenterX(), rect.exactCenterY()) }
        val stroke = android.accessibilityservice.GestureDescription.StrokeDescription(path, 0L, 60L)
        dispatchGesture(
            android.accessibilityservice.GestureDescription.Builder()
                .addStroke(stroke)
                .build(),
            null,
            null,
        )
    }

    private companion object {
        const val NETEASE_PACKAGE = "com.netease.cloudmusic"
        const val MAX_NODE_VISITS = 600
        const val CLICK_COOLDOWN_MS = 3_000L
        const val MIN_AD_WATCH_MS = 18_000L
        const val REARM_COOLDOWN_MS = 6_000L

        /** 官方 App 里「看广告免费听」入口的常见文案。 */
        val ENTRY_PATTERNS = listOf(
            Regex("看.{0,6}广告.{0,8}(免费听|听完整|领取)"),
            Regex("免费听.{0,6}(完整版|整首)"),
            Regex("(看|观看)广告(领|免)"),
            Regex("广告.{0,4}免费.{0,4}(听|畅听)"),
            Regex("领.{0,2}(免费听|时长)"),
        )

        /** 广告播放结束后需要点的按钮文案。 */
        val AD_CLOSE_PATTERNS = listOf(
            Regex("立即领取"),
            Regex("领取(奖励|奖励时长|免费听)?"),
            Regex("^跳过广告?$"),
            Regex("^跳过$"),
            Regex("^关闭$"),
            Regex("^x$|^×$|✕"),
        )
    }
}
