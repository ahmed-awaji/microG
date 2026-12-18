package com.example.accessibility

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.TextView
import com.example.data.DeviceInspector
import com.example.data.KnownPackages
import com.example.model.SetupMethod
import kotlin.math.abs

class MasGuideAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var stopOverlayView: View? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastActionTimeMs = 0L

    private enum class AutomationPhase {
        IDLE,
        INSTALL_MICROG_SERVICES,
        GRANT_MICROG_SERVICES_PERMS,
        INSTALL_MICROG_COMPANION,
        GRANT_MICROG_COMPANION_PERMS,
        INSTALL_GBOX,
        OPEN_GBOX_AND_CREATE_SHORTCUT,
        DONE
    }

    private var currentPhase = AutomationPhase.IDLE

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        AssistantController.setServiceConnected(true)

        AssistantController.onStartRequested = { method ->
            startAutomation(method)
        }
        AssistantController.onStopRequested = {
            stopAutomation()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val state = AssistantController.state.value
        if (!state.isRunning || event == null) return

        val pkgName = event.packageName?.toString().orEmpty()
        if (pkgName.isBlank()) return

        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs < 1100L) return

        val root = rootInActiveWindow ?: return
        try {
            // Privacy & security guard: never automate or read login / password pages
            if (containsPasswordField(root)) {
                AssistantController.requestStop(
                    reasonAr = "توقف المساعد لحماية صفحة تسجيل الدخول",
                    reasonEn = "Paused safely on sign-in screen"
                )
                removeFloatingStopButton()
                return
            }

            when (pkgName) {
                KnownPackages.HUAWEI_APPGALLERY -> handleAppGalleryScreen(root)
                "com.android.settings",
                "com.android.permissioncontroller",
                "com.google.android.permissioncontroller" -> handleSettingsOrPermissionScreen(root)
                "com.gbox.android" -> handleGBoxScreen(root)
            }
        } finally {
            @Suppress("DEPRECATION")
            root.recycle()
        }
    }

    override fun onInterrupt() {
        stopAutomation()
    }

    override fun onDestroy() {
        removeFloatingStopButton()
        AssistantController.setServiceConnected(false)
        AssistantController.onStartRequested = null
        AssistantController.onStopRequested = null
        super.onDestroy()
    }

    private fun startAutomation(method: SetupMethod) {
        showFloatingStopButton()
        val inspector = DeviceInspector(this)
        val statuses = inspector.inspectCorePackages().associateBy { it.id }

        val microGServicesInstalled = statuses["microg_services"]?.isInstalled == true
        val microGCompanionInstalled = statuses["microg_companion"]?.isInstalled == true
        val gboxInstalled = statuses["gbox"]?.isInstalled == true

        when {
            !microGServicesInstalled && method == SetupMethod.AUTO_APPGALLERY -> {
                currentPhase = AutomationPhase.INSTALL_MICROG_SERVICES
                AssistantController.updateProgress(
                    step = 1,
                    titleAr = "فتح متجر هواوي لتثبيت خدمات المايكرو جي",
                    titleEn = "Opening AppGallery for microG Service",
                    logEntry = "Phase 1: Searching microG Service in AppGallery"
                )
                inspector.openAppGallerySearch("microG Service")
            }
            microGServicesInstalled && (statuses["microg_services"]?.grantedPermissionsCount ?: 0) < 2 -> {
                currentPhase = AutomationPhase.GRANT_MICROG_SERVICES_PERMS
                val pkg = statuses["microg_services"]?.installedPackageName ?: KnownPackages.MICROG_SERVICES_CANDIDATES.first()
                AssistantController.updateProgress(
                    step = 2,
                    titleAr = "فتح أذونات خدمات المايكرو جي",
                    titleEn = "Configuring microG Services permissions",
                    logEntry = "Phase 2: Opening App Info for $pkg"
                )
                inspector.openAppInfoSettings(pkg)
            }
            !microGCompanionInstalled && method == SetupMethod.AUTO_APPGALLERY -> {
                currentPhase = AutomationPhase.INSTALL_MICROG_COMPANION
                AssistantController.updateProgress(
                    step = 3,
                    titleAr = "فتح متجر هواوي لتثبيت مرافق المايكرو جي",
                    titleEn = "Opening AppGallery for microG Companion",
                    logEntry = "Phase 3: Searching microG Companion in AppGallery"
                )
                inspector.openAppGallerySearch("microG Companion")
            }
            !gboxInstalled && method == SetupMethod.AUTO_APPGALLERY -> {
                currentPhase = AutomationPhase.INSTALL_GBOX
                AssistantController.updateProgress(
                    step = 4,
                    titleAr = "فتح متجر هواوي لتثبيت GBox",
                    titleEn = "Opening AppGallery for GBox",
                    logEntry = "Phase 4: Searching GBox in AppGallery"
                )
                inspector.openAppGallerySearch("GBox")
            }
            gboxInstalled -> {
                currentPhase = AutomationPhase.OPEN_GBOX_AND_CREATE_SHORTCUT
                AssistantController.updateProgress(
                    step = 5,
                    titleAr = "فتح GBox لتجهيز متجر قوقل",
                    titleEn = "Opening GBox for Google Play",
                    logEntry = "Phase 5: Launching GBox"
                )
                inspector.launchInstalledApp("com.gbox.android")
            }
            else -> {
                currentPhase = AutomationPhase.DONE
                AssistantController.updateProgress(
                    step = 5,
                    titleAr = "يرجى تثبيت الحزم المفقودة أو المتابعة من الخطوات",
                    titleEn = "Install missing packages or continue in Steps",
                    logEntry = "Offline mode check completed"
                )
                mainHandler.postDelayed({ stopAutomation() }, 2500L)
            }
        }
    }

    private fun stopAutomation() {
        currentPhase = AutomationPhase.IDLE
        removeFloatingStopButton()
    }

    private fun handleAppGalleryScreen(root: AccessibilityNodeInfo) {
        val installLabels = listOf("تثبيت", "Install", "تنزيل", "Download", "تحديث", "Update")
        for (label in installLabels) {
            val nodes = root.findAccessibilityNodeInfosByText(label)
            val clickable = nodes.firstOrNull { it.isClickable && it.isEnabled }
            if (clickable != null) {
                lastActionTimeMs = System.currentTimeMillis()
                clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                AssistantController.updateProgress(
                    step = AssistantController.state.value.progressStep,
                    titleAr = "تم الضغط على $label في متجر هواوي",
                    titleEn = "Tapped $label in AppGallery",
                    logEntry = "AppGallery: Clicked $label"
                )
                return
            }
        }
    }

    private fun handleSettingsOrPermissionScreen(root: AccessibilityNodeInfo) {
        val priorityLabels = listOf(
            "الأذونات", "Permissions",
            "طوال الوقت", "Allow all the time",
            "أثناء الاستخدام فقط", "أثناء استخدام التطبيق", "While using the app",
            "السماح", "سماح", "Allow", "موافق", "OK"
        )
        for (label in priorityLabels) {
            val nodes = root.findAccessibilityNodeInfosByText(label)
            for (node in nodes) {
                val target = findClickableParent(node)
                if (target != null && target.isEnabled) {
                    lastActionTimeMs = System.currentTimeMillis()
                    target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    AssistantController.updateProgress(
                        step = AssistantController.state.value.progressStep,
                        titleAr = "ضبط الصلاحية: $label",
                        titleEn = "Configured permission: $label",
                        logEntry = "Permissions: Clicked $label"
                    )
                    return
                }
            }
        }
    }

    private fun handleGBoxScreen(root: AccessibilityNodeInfo) {
        val gboxLabels = listOf("موافق", "Agree", "متابعة", "Continue", "إنشاء اختصار", "Create shortcut")
        for (label in gboxLabels) {
            val nodes = root.findAccessibilityNodeInfosByText(label)
            val target = nodes.firstOrNull { findClickableParent(it) != null }?.let { findClickableParent(it) }
            if (target != null && target.isEnabled) {
                lastActionTimeMs = System.currentTimeMillis()
                target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                AssistantController.updateProgress(
                    step = 5,
                    titleAr = "تجهيز GBox: $label",
                    titleEn = "GBox setup: $label",
                    logEntry = "GBox: Clicked $label"
                )
                return
            }
        }
    }

    private fun findClickableParent(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        var current = node
        var depth = 0
        while (current != null && depth < 5) {
            if (current.isClickable) return current
            current = current.parent
            depth++
        }
        return null
    }

    private fun containsPasswordField(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        if (node.isPassword) return true
        for (i in 0 until node.childCount) {
            if (containsPasswordField(node.getChild(i))) return true
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showFloatingStopButton() {
        mainHandler.post {
            if (stopOverlayView != null) return@post
            val wm = windowManager ?: return@post

            val density = resources.displayMetrics.density
            val dp = { v: Int -> (v * density).toInt() }

            val container = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(10), dp(16), dp(10))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#B91C1C"))
                    cornerRadius = dp(24).toFloat()
                }
                elevation = dp(8).toFloat()
            }

            val iconBox = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply {
                    marginEnd = dp(8)
                }
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(2).toFloat()
                }
            }

            val label = TextView(this).apply {
                text = "إيقاف المساعد"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }

            container.addView(iconBox)
            container.addView(label)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                x = dp(20)
                y = dp(96)
            }

            var initialX = 0
            var initialY = 0
            var touchStartX = 0f
            var touchStartY = 0f
            var isDragging = false

            container.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        touchStartX = event.rawX
                        touchStartY = event.rawY
                        isDragging = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (touchStartX - event.rawX).toInt()
                        val dy = (touchStartY - event.rawY).toInt()
                        if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
                            isDragging = true
                            params.x = initialX + dx
                            params.y = initialY + dy
                            runCatching { wm.updateViewLayout(container, params) }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!isDragging) {
                            AssistantController.requestStop()
                            removeFloatingStopButton()
                        }
                        true
                    }
                    else -> false
                }
            }

            try {
                wm.addView(container, params)
                stopOverlayView = container
            } catch (_: Exception) {
                stopOverlayView = null
            }
        }
    }

    private fun removeFloatingStopButton() {
        mainHandler.post {
            val view = stopOverlayView ?: return@post
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
            } finally {
                stopOverlayView = null
            }
        }
    }

    @Suppress("unused")
    private fun openOwnSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }
}
