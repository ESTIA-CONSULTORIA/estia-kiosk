package com.estia.kiosk

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * PLAN B: si el equipo no se pudo volver Device Owner, este servicio de accesibilidad
 * detecta apps no autorizadas y regresa al kiosco.
 * Con Device Owner activo no hace nada (el sistema ya bloquea).
 *
 * Reglas para no estorbar al sistema:
 *  - Solo se bloquean paquetes que son APPS ABIERTABLES (tienen ícono en el menú).
 *    Ventanas de servicios, permisos, teclados y diálogos del sistema se ignoran.
 *  - Válvula de seguridad: si el vigilante se dispara demasiadas veces en poco
 *    tiempo (bucle), se pausa 5 minutos para que nunca deje al equipo encerrado.
 */
class GuardService : AccessibilityService() {

    private val recentKicks = ArrayDeque<Long>()

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        if (Policy(this).isOwner) return
        val prefs = Prefs(this)
        if (prefs.inMaintenance()) return
        if (pkg == packageName || isSystemSafe(pkg)) return
        if (prefs.inSchedule() && pkg in prefs.allowed) return
        // Solo se bloquean apps que el usuario puede abrir desde el menú.
        if (!isLaunchable(pkg)) return

        // Válvula de seguridad contra bucles.
        val now = System.currentTimeMillis()
        recentKicks.addLast(now)
        while (recentKicks.isNotEmpty() && now - recentKicks.first() > 30_000L) recentKicks.removeFirst()
        if (recentKicks.size > 12) {
            prefs.maintenanceUntil = now + 5 * 60_000L
            recentKicks.clear()
            prefs.lastBlocked = "PAUSA AUTOMATICA 5 min (bucle) | $pkg"
            return
        }

        prefs.lastBlocked = "%s | %s | %s".format(
            pkg, event.className ?: "?",
            java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.ROOT).format(java.util.Date())
        )
        startActivity(
            Intent(this, LauncherActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
    }

    private fun isLaunchable(pkg: String): Boolean = try {
        packageManager.getLaunchIntentForPackage(pkg) != null
    } catch (_: Exception) { false }

    private fun isSystemSafe(pkg: String): Boolean {
        val p = pkg.lowercase()
        // Cualquier teclado instalado (sea cual sea su nombre) nunca se bloquea.
        try {
            val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                as android.view.inputmethod.InputMethodManager
            if (imm.inputMethodList.any { it.packageName == pkg }) return true
        } catch (_: Exception) { }
        return p == "android" || p.contains("systemui") || p.contains("inputmethod") ||
            p.contains("keyboard") || p.contains("honeyboard") || p.contains("gboard") ||
            p.contains("latin")
    }

    override fun onInterrupt() {}
}
