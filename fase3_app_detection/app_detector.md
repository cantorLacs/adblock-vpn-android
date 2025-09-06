# Active App Detector - Checklist de Implementación

## 📋 **Tareas de Implementación**

### Detección de apps en primer plano
- [ ] Implementar listener para cambios de app en foreground
- [ ] Usar UsageStatsManager para detectar app activa (API 21+)
- [ ] Fallback con ActivityManager para versiones anteriores
- [ ] Solicitar permiso USAGE_STATS si es necesario
- [ ] Cache de app actualmente en primer plano

### Correlación con tráfico de red
- [ ] Asociar DNS queries con app específica usando UID
- [ ] Mantener mapping de UID → package name
- [ ] Detectar cuando app inicia actividad publicitaria
- [ ] Timestamping de eventos de red por app

### Detección de patterns de gaming
- [ ] Detectar cuando se abren juegos conocidos
- [ ] Identificar eventos típicos de gaming (level complete, etc.)
- [ ] Correlacionar timing con aparición de anuncios
- [ ] Mantener histórico de comportamiento por juego

### Estado de apps
- [ ] Tracking de estado por app (active, background, closed)
- [ ] Duración de sesiones de uso
- [ ] Frecuencia de uso por app
- [ ] Detección de gaming sessions

## 🔧 **Detalles Técnicos**

### Core detector class
```kotlin
class ActiveAppDetector(private val context: Context) {
    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private var currentForegroundApp: String? = null
    private val appStateListeners = mutableListOf<AppStateListener>()
    
    fun startMonitoring()
    fun stopMonitoring()
    fun getCurrentForegroundApp(): String?
    fun isAppActive(packageName: String): Boolean
    fun addAppStateListener(listener: AppStateListener)
    
    private fun pollForegroundApp()
    private fun onForegroundAppChanged(packageName: String)
}

interface AppStateListener {
    fun onAppBecameActive(packageName: String)
    fun onAppWentBackground(packageName: String)
    fun onAppClosed(packageName: String)
}

data class AppState(
    val packageName: String,
    val state: AppLifecycleState,
    val timestamp: Long,
    val sessionDuration: Long = 0
)

enum class AppLifecycleState {
    ACTIVE, BACKGROUND, CLOSED
}
```

### Usage stats integration
```kotlin
private fun getCurrentAppFromUsageStats(): String? {
    val currentTime = System.currentTimeMillis()
    val queryTime = currentTime - 1000 * 60 // Last minute
    
    val usageStats = usageStatsManager.queryUsageStats(
        UsageStatsManager.INTERVAL_DAILY,
        queryTime,
        currentTime
    )
    
    return usageStats?.maxByOrNull { it.lastTimeUsed }?.packageName
}
```

### Gaming detection
```kotlin
class GamingDetector {
    private val knownGames = setOf(
        "com.king.candycrushsaga",
        "com.kiloo.subwaysurf",
        "com.rovio.angrybirds",
        "com.supercell.clashofclans"
        // ... más juegos
    )
    
    fun isGamingApp(packageName: String): Boolean
    fun detectGamingSession(packageName: String, duration: Long): GamingSession?
    fun predictAdTiming(packageName: String): Long?
}

data class GamingSession(
    val packageName: String,
    val startTime: Long,
    val expectedAdIntervals: List<Long>
)
```

## 📝 **Testing**

### Tests unitarios
- [ ] Test de detección de app foreground
- [ ] Test de mapping UID → package name
- [ ] Test de listeners de estado
- [ ] Test de gaming detection logic

### Tests de integración
- [ ] Test con apps reales en foreground/background
- [ ] Test de performance con monitoring continuo
- [ ] Test de accuracy de detección
- [ ] Test de battery usage

### Tests manuales
- [ ] Abrir/cerrar diferentes apps y verificar detección
- [ ] Probar con juegos conocidos
- [ ] Verificar correlación con aparición de anuncios
- [ ] Test de accuracy durante multitasking

## 🐛 **Debugging**

### Logs importantes
- [ ] Log de cambios de app foreground
- [ ] Log de correlaciones DNS → app
- [ ] Log de gaming sessions detectadas
- [ ] Log de errores de permisos

### Monitoring
- [ ] Dashboard de apps actualmente detectadas
- [ ] Timeline de cambios de estado
- [ ] Accuracy metrics
- [ ] Performance metrics (CPU, memory)

## ✅ **Criterios de Aceptación**

- [ ] Detecta correctamente app en foreground > 95% accuracy
- [ ] Correlaciona DNS traffic con app correcta > 90% accuracy
- [ ] Detecta gaming apps conocidas > 99% accuracy
- [ ] Latencia de detección < 2 segundos
- [ ] Battery usage < 2% adicional
- [ ] No requiere permisos invasivos

## 🎯 **Gaming Apps Support**

### Apps de alta prioridad para testing
```kotlin
val HIGH_PRIORITY_GAMES = mapOf(
    "com.king.candycrushsaga" to "Candy Crush Saga",
    "com.kiloo.subwaysurf" to "Subway Surfers", 
    "com.supercell.clashofclans" to "Clash of Clans",
    "com.rovio.angrybirds" to "Angry Birds",
    "com.outfit7.mytalkingtomfriends" to "My Talking Tom"
)
```

### Ad patterns por juego
```kotlin
val GAME_AD_PATTERNS = mapOf(
    "com.king.candycrushsaga" to AdPattern(
        interstitialAfterLevels = 3,
        rewardAdsAvailable = true,
        bannerAdsConstant = false
    ),
    "com.kiloo.subwaysurf" to AdPattern(
        interstitialAfterCrash = true,
        rewardAdsForRevive = true,
        bannerAdsConstant = false
    )
)
```

## 🚀 **Features Avanzadas**

### Predictive detection
- [ ] Machine learning para predecir cuándo aparecerán ads
- [ ] Análisis de patrones de usuario por app
- [ ] Optimización de timing de bloqueo
- [ ] Adaptive detection basada en historial

### Privacy-focused
- [ ] Minimal data collection
- [ ] Local processing only
- [ ] No analytics enviadas a servidores
- [ ] User control sobre qué se trackea

## 🔄 **Estado**

**Progreso**: 0/28 tareas  
**Estado**: ⏳ Pendiente  
**Dependencias**: Fase 2 completada  
**Asignado a**: TBD  
**Fecha inicio**: TBD  
**Fecha fin estimada**: TBD  

## 📂 **Archivos a crear/modificar**

- `app/src/main/java/com/lacs/addblocktest/detection/ActiveAppDetector.kt`
- `app/src/main/java/com/lacs/addblocktest/detection/GamingDetector.kt`
- `app/src/main/java/com/lacs/addblocktest/detection/AppStateListener.kt`
- `app/src/main/AndroidManifest.xml` (agregar permisos)
- `app/src/test/java/com/lacs/addblocktest/detection/ActiveAppDetectorTest.kt`

---

**Actualizado**: 5 de septiembre de 2025
