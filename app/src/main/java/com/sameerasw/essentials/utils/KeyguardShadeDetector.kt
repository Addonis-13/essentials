/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Utilities
 * File: KeyguardShadeDetector.kt
 * Description: Tells whether the notification shade or quick settings are pulled down over the lock screen.
 */

package com.sameerasw.essentials.utils

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo

// On the lock screen the shade shares the NotificationShade window with the keyguard, so no window changes when it
// opens: look for its views instead (same markers as LockscreenShortcutDetector's occluding ones, bouncer aside)
object KeyguardShadeDetector {
    private const val SYSTEM_UI = "com.android.systemui"
    private const val MAX_NODES = 600
    private val SHADE_MARKERS =
        listOf("element:shade", "element:quickSettings", "shade_header_root", "quick_qs_panel", "quick_settings_panel")

    fun isShadeOpen(service: AccessibilityService): Boolean {
        val roots =
            try {
                service.windows.mapNotNull { it.root }.filter { it.packageName?.toString() == SYSTEM_UI }
            } catch (_: Exception) {
                emptyList()
            }
        // No content-change events reach the service, so System UI's cached nodes go stale between scans
        val canClearSubtree = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        for (root in roots) {
            if (canClearSubtree) {
                service.clearCachedSubtree(root)
                root.refresh()
            }
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.add(root)
            var visited = 0
            while (queue.isNotEmpty() && visited < MAX_NODES) {
                val node = queue.removeFirst()
                visited++
                if (!canClearSubtree) node.refresh()
                if (!node.isVisibleToUser) continue
                val id = node.viewIdResourceName?.substringAfter(":id/").orEmpty()
                if (SHADE_MARKERS.any { id.contains(it) }) return true
                for (i in 0 until node.childCount) {
                    node.getChild(i)?.let { queue.add(it) }
                }
            }
        }
        return false
    }
}
