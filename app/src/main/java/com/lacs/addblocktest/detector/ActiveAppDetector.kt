package com.lacs.addblocktest.detector

import android.app.ActivityManager
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

/**
 * Detector de aplicación activa en tiempo real
 * Utiliza múltiples métodos para detectar la app en primer plano
 */
class ActiveAppDetector(private val context: Context) {
    
    companion object {
        private const val TAG = "ActiveAppDetector"
        private const val RECENT_TIME_WINDOW = 2000L // 2 segundos
    }
    
    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val packageManager = context.packageManager
    
    // Cache de información de apps
    private val appInfoCache = ConcurrentHashMap<String, AppInfo>()
    private val currentActiveApp = AtomicReference<AppInfo?>()
    
    // Lista de apps de gaming conocidas
    private val knownGamingApps = setOf(
        "com.king.candycrushsaga",
        "com.kiloo.subwaysurf",
        "com.supercell.clashofclans",
        "com.supercell.clashroyale",
        "com.playrix.gardenscapes",
        "com.playrix.homescapes",
        "com.outfit7.mytalkingtomfriends",
        "com.miniclip.eightballpool",
        "com.supercell.brawlstars",
        "com.mojang.minecraftpe",
        "com.ea.gp.fifamobile",
        "com.roblox.client",
        "com.tencent.ig", // PUBG Mobile
        "com.activision.callofduty.shooter", // COD Mobile
        "com.garena.game.freefire", // Free Fire
        "com.unity.purchasing.example", // Unity Example apps
        "com.DefaultCompany" // Default Unity package
    )
    
    /**
     * Detecta la aplicación actualmente en primer plano
     */
    fun detectActiveApp(): AppInfo? {
        return try {
            val activeApp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                detectActiveAppModern()
            } else {
                detectActiveAppLegacy()
            }
            
            // Actualizar cache y referencia actual
            activeApp?.let { app ->
                appInfoCache[app.packageName] = app
                currentActiveApp.set(app)
                Log.d(TAG, "Active app detected: ${app.appName} (${app.packageName})")
            }
            
            activeApp
            
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting active app", e)
            null
        }
    }
    
    /**
     * Detecta app activa usando UsageStatsManager (Android 5.0+)
     */
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    private fun detectActiveAppModern(): AppInfo? {
        usageStatsManager?.let { statsManager ->
            val endTime = System.currentTimeMillis()
            val startTime = endTime - RECENT_TIME_WINDOW
            
            val usageStatsList = statsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_BEST,
                startTime,
                endTime
            )
            
            // Encontrar la app con el timestamp más reciente
            val recentApp = usageStatsList
                ?.filter { it.lastTimeUsed > startTime }
                ?.maxByOrNull { it.lastTimeUsed }
            
            return recentApp?.let { stats ->
                createAppInfo(stats.packageName)
            }
        }
        
        return null
    }
    
    /**
     * Detecta app activa usando ActivityManager (Deprecated pero funcional)
     */
    @Suppress("DEPRECATION")
    private fun detectActiveAppLegacy(): AppInfo? {
        return try {
            val runningTasks = activityManager.getRunningTasks(1)
            if (runningTasks.isNotEmpty()) {
                val topActivity = runningTasks[0].topActivity
                topActivity?.packageName?.let { packageName ->
                    createAppInfo(packageName)
                }
            } else null
        } catch (e: SecurityException) {
            Log.w(TAG, "No permission for getRunningTasks", e)
            null
        }
    }
    
    /**
     * Crea objeto AppInfo para un package name
     */
    private fun createAppInfo(packageName: String): AppInfo? {
        // Verificar cache primero
        appInfoCache[packageName]?.let { return it }
        
        return try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            val appName = packageManager.getApplicationLabel(applicationInfo).toString()
            val isSystemApp = (applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isGamingApp = isGamingApp(packageName, appName)
            
            AppInfo(
                packageName = packageName,
                appName = appName,
                isSystemApp = isSystemApp,
                isGamingApp = isGamingApp,
                category = determineAppCategory(packageName, appName, applicationInfo),
                lastDetected = System.currentTimeMillis()
            )
            
        } catch (e: PackageManager.NameNotFoundException) {
            Log.w(TAG, "Package not found: $packageName", e)
            null
        }
    }
    
    /**
     * Determina si una app es de gaming
     */
    private fun isGamingApp(packageName: String, appName: String): Boolean {
        // Verificar lista conocida
        if (knownGamingApps.contains(packageName)) return true
        
        // Verificar por categoría
        try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (applicationInfo.category == ApplicationInfo.CATEGORY_GAME) return true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error checking app category", e)
        }
        
        // Verificar por nombre (heurística)
        val gamingKeywords = listOf("game", "play", "casino", "puzzle", "adventure", "action", "racing")
        val lowercaseName = appName.lowercase()
        return gamingKeywords.any { lowercaseName.contains(it) }
    }
    
    /**
     * Determina la categoría de una app
     */
    private fun determineAppCategory(packageName: String, appName: String, appInfo: ApplicationInfo): AppCategory {
        // Gaming apps
        if (isGamingApp(packageName, appName)) return AppCategory.GAMING
        
        // System apps
        if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return AppCategory.SYSTEM
        
        // Redes sociales
        val socialApps = setOf("com.facebook.", "com.instagram.", "com.twitter.", "com.snapchat.", "com.tiktok.")
        if (socialApps.any { packageName.startsWith(it) }) return AppCategory.SOCIAL
        
        // Navegadores
        val browserApps = setOf("com.android.chrome", "com.mozilla.firefox", "com.opera.", "com.microsoft.emmx")
        if (browserApps.any { packageName.startsWith(it) }) return AppCategory.BROWSER
        
        // Multimedia
        val mediaApps = setOf("com.google.android.youtube", "com.netflix.", "com.spotify.", "com.amazon.avod")
        if (mediaApps.any { packageName.startsWith(it) }) return AppCategory.MEDIA
        
        return AppCategory.OTHER
    }
    
    /**
     * Obtiene la app actualmente activa (desde cache)
     */
    fun getCurrentActiveApp(): AppInfo? = currentActiveApp.get()
    
    /**
     * Verifica si una app específica está activa
     */
    fun isAppActive(packageName: String): Boolean {
        return getCurrentActiveApp()?.packageName == packageName
    }
    
    /**
     * Verifica si hay una app de gaming activa
     */
    fun isGamingAppActive(): Boolean {
        return getCurrentActiveApp()?.isGamingApp == true
    }
    
    /**
     * Obtiene todas las apps detectadas en el cache
     */
    fun getCachedApps(): List<AppInfo> {
        return appInfoCache.values.toList().sortedByDescending { it.lastDetected }
    }
    
    /**
     * Limpia el cache de apps
     */
    fun clearCache() {
        appInfoCache.clear()
        currentActiveApp.set(null)
    }
}

/**
 * Información de una aplicación detectada
 */
data class AppInfo(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val isGamingApp: Boolean,
    val category: AppCategory,
    val lastDetected: Long
)

/**
 * Categorías de aplicaciones
 */
enum class AppCategory {
    GAMING,
    SOCIAL,
    BROWSER,
    MEDIA,
    SYSTEM,
    OTHER
}
