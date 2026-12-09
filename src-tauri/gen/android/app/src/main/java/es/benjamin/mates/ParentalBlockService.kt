package es.benjamin.mates

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

/**
 * Servicio de accesibilidad que mide el uso de las apps y muestra el bloqueo
 * parental cuando se agota el tiempo diario.
 *
 * Los eventos, el ticker y el overlay se gestionan en un hilo propio para no
 * bloquear el hilo principal, que comparte proceso con el WebView de la app.
 */
class ParentalBlockService : AccessibilityService() {
    companion object {
        private const val OWN_PACKAGE = "es.benjamin.mates"
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
        private const val TICK_MS = 5000L
        private const val OVERLAY_SUPPRESS_MS = 4000L
    }

    private lateinit var windowManager: WindowManager
    private lateinit var handler: Handler
    private var workerThread: HandlerThread? = null
    private var overlay: View? = null
    private var currentPackage: String? = null
    private var lastTick = 0L
    private var homePackage: String? = null
    private var imePackage: String? = null
    private var imeVisible = false
    private var suppressOverlay = false
    private var cachedEnabled = false
    private var cachedBlocked = false

    private val ticker = object : Runnable {
        override fun run() {
            tick()
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ParentalBridge.init(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startWorker()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        ParentalBridge.init(this)
        ParentalBridge.setService(this)
        homePackage = ParentalBridge.getHomePackage()
        ParentalBridge.getDialerPackage()?.let { ParentalBridge.nativeSetDialerPackage(it) }
        imePackage = ParentalBridge.getImePackage()
        imePackage?.let { ParentalBridge.nativeSetImePackage(it) }
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        handler.post {
            if (currentPackage == null) {
                currentPackage = usageForegroundPackage()
                lastTick = System.currentTimeMillis()
            }
        }
    }

    override fun onDestroy() {
        stopWorker()
        ParentalBridge.clearService(this)
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString()
        handler.post { handleEvent(packageName) }
    }

    /**
     * Arranca el hilo de trabajo que procesa eventos, ticker y overlay.
     */
    private fun startWorker() {
        if (workerThread != null) return
        val thread = HandlerThread("ParentalBlock")
        thread.start()
        workerThread = thread
        handler = Handler(thread.looper)
    }

    /**
     * Detiene el hilo de trabajo tras retirar el overlay.
     */
    private fun stopWorker() {
        val thread = workerThread ?: return
        handler.post {
            handler.removeCallbacks(ticker)
            hideOverlay()
        }
        workerThread = null
        thread.quitSafely()
    }

    /**
     * Procesa un cambio de ventana en el hilo de trabajo.
     *
     * @param packageName paquete del evento, puede ser nulo o vacio.
     */
    private fun handleEvent(packageName: String?) {
        val ownForeground = ParentalBridge.foregroundPackage()
        if (ownForeground != null) {
            // Mientras una app propia esta en primer plano, las ventanas
            // transitorias de otros paquetes no cambian la app activa.
            if (currentPackage != ownForeground) {
                flushUsage()
                currentPackage = ownForeground
            }
            lastTick = System.currentTimeMillis()
            refreshState()
            hideOverlay()
            return
        }
        val resolved = packageName?.takeIf { it.isNotEmpty() } ?: usageForegroundPackage() ?: return
        if (resolved == imePackage) {
            if (!imeVisible) {
                flushUsage()
                imeVisible = true
                lastTick = System.currentTimeMillis()
                refreshState()
                evaluate()
            }
            return
        }
        val wasImeVisible = imeVisible
        imeVisible = false
        if (wasImeVisible) lastTick = System.currentTimeMillis()
        // Los eventos del propio overlay no cambian la app que hay debajo.
        if (resolved == OWN_PACKAGE) return
        if (resolved == currentPackage) return
        switchTo(resolved)
    }

    /**
     * Cambia la app en primer plano, midiendo el tiempo de la anterior.
     */
    private fun switchTo(packageName: String) {
        flushUsage()
        currentPackage = packageName
        lastTick = System.currentTimeMillis()
        refreshState()
        evaluate()
    }

    /**
     * Obtiene el paquete en primer plano a partir del ultimo evento de actividad
     * resumida del historial de uso.
     */
    private fun usageForegroundPackage(): String? {
        val manager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val events = manager.queryEvents(now - 10 * 60_000, now)
        val event = UsageEvents.Event()
        var latest: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                latest = event.packageName
            }
        }
        if (latest != null) return latest
        val stats = manager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            now - 60_000,
            now
        ) ?: return null
        return stats.maxByOrNull { it.lastTimeUsed }?.packageName
    }

    /**
     * Ejecuta el ciclo periodico: mide uso, comprueba el bloqueo y actualiza el overlay.
     *
     * Si una app propia esta en primer plano, manda sobre cualquier otra ventana.
     * Si una ventana transitoria (System UI, overlay, teclado) dejo el paquete actual
     * desfasado, lo corrige con el historial de uso para no pausar la medicion.
     */
    private fun tick() {
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val now = System.currentTimeMillis()
        if (!power.isInteractive || keyguard.isKeyguardLocked) {
            lastTick = now
            hideOverlay()
            return
        }
        val ownForeground = ParentalBridge.foregroundPackage()
        if (ownForeground != null) {
            if (currentPackage != ownForeground) {
                flushUsage()
                currentPackage = ownForeground
            }
            lastTick = now
            refreshState()
            hideOverlay()
            return
        }
        val foreground = usageForegroundPackage()
        if (foreground != null && foreground != currentPackage) {
            switchTo(foreground)
            return
        }
        flushUsage()
        lastTick = now
        refreshState()
        evaluate()
    }

    /**
     * Recarga el estado parental cacheado desde Rust.
     */
    private fun refreshState() {
        cachedEnabled = ParentalBridge.nativeIsEnabled()
        cachedBlocked = cachedEnabled && ParentalBridge.nativeIsBlocked()
    }

    /**
     * Suma a Rust el tiempo transcurrido si la app en primer plano consume tiempo.
     */
    private fun flushUsage() {
        if (imeVisible) return
        val packageName = currentPackage ?: return
        val now = System.currentTimeMillis()
        if (lastTick == 0L) {
            lastTick = now
            return
        }
        // Evita contar periodos largos con la pantalla apagada o el proceso suspendido.
        val seconds = ((now - lastTick) / 1000).coerceAtMost(10)
        lastTick = now
        if (seconds <= 0) return
        if (packageName == OWN_PACKAGE || packageName == SYSTEM_UI_PACKAGE) return
        if (ParentalBridge.foregroundPackage() == packageName) return
        if (packageName == homePackage) return
        if (ParentalBridge.nativeIsPackageAllowed(packageName)) return
        if (!cachedEnabled || cachedBlocked) return
        cachedBlocked = ParentalBridge.nativeAddUsage(seconds)
    }

    /**
     * Muestra u oculta el overlay segun la app en primer plano y el estado de Rust.
     */
    private fun evaluate() {
        if (ParentalBridge.foregroundPackage() != null) {
            hideOverlay()
            return
        }
        if (suppressOverlay) {
            hideOverlay()
            return
        }
        val packageName = currentPackage
        if (packageName == null || packageName == SYSTEM_UI_PACKAGE) {
            hideOverlay()
            return
        }
        if (ParentalBridge.nativeIsPackageAllowed(packageName) || !cachedBlocked) {
            hideOverlay()
            return
        }
        showOverlay()
    }

    /**
     * Anade el overlay de bloqueo a la ventana si no esta visible.
     */
    private fun showOverlay() {
        if (overlay != null) return
        if (!Settings.canDrawOverlays(this)) return
        val view = LayoutInflater.from(this).inflate(R.layout.overlay_bloqueo, null)
        view.setOnClickListener { }
        val windowType = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        view.findViewById<View>(R.id.overlay_open_app).setOnClickListener { openMates() }
        windowManager.addView(view, params)
        overlay = view
    }

    /**
     * Quita el overlay de bloqueo si esta visible.
     */
    private fun hideOverlay() {
        val view = overlay ?: return
        overlay = null
        try {
            windowManager.removeView(view)
        } catch (_: IllegalArgumentException) {
        }
    }

    /**
     * Quita el overlay inmediatamente cuando Rust reinicia el tiempo o concede un bonus.
     */
    fun hideOverlayNow() {
        handler.post { hideOverlay() }
    }

    /**
     * Ajusta el paquete actual cuando una app propia pasa a primer plano.
     *
     * @param packageName paquete propio que acaba de pasar a primer plano.
     */
    fun onForegroundPackage(packageName: String) {
        handler.post {
            flushUsage()
            currentPackage = packageName
            lastTick = System.currentTimeMillis()
            refreshState()
            hideOverlay()
        }
    }

    /**
     * Limpia el paquete actual cuando una app propia deja el primer plano.
     *
     * @param packageName paquete propio que ha pasado a segundo plano.
     */
    fun onBackgroundPackage(packageName: String) {
        handler.post {
            if (currentPackage != packageName) return@post
            currentPackage = null
            lastTick = System.currentTimeMillis()
            refreshState()
            hideOverlay()
        }
    }

    /**
     * Abre la app de Mates para pedir mas tiempo.
     */
    private fun openMates() {
        hideOverlay()
        suppressOverlay = true
        handler.postDelayed({ suppressOverlay = false }, OVERLAY_SUPPRESS_MS)
        val intent = packageManager.getLaunchIntentForPackage(OWN_PACKAGE) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }
}
