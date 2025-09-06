# Componentes y Funcionalidades - VPN Ad Blocker

## 1. Arquitectura General del Sistema

### Componentes principales:
```
[MainActivity] → [VpnManager] → [AdBlockVpnService]
                               ### 3.4 StatisticsActivity
**Responsabi### 4.2 Gaming Mo### 4.3 Smart Filtering
**Propósito**: Filtrado inteligente adaptativo
**Características**:
- **Detectar patrones de anuncios por app específica**
- Machine learning para identificar nuevos dominios de anuncios
- **Whitelist automática para funcionalidad crítica basada en comportamiento de apps**
- **Adaptación basada en apps actualmente en uso**

### 4.4 App Activity Monitoring
**Propósito**: Sistema de monitoreo inteligente de apps
**Características**:
- Detección automática de apps que usan anuncios
- Tracking de patrones de uso de anuncios por app
- Correlación entre eventos de app y requests de anuncios
- Predicción de cuándo aparecerán anuncios
- Auto-learning de comportamientos específicos por app

### 4.5 Stealth Modepósito**: Optimizar para experiencia de gaming
**Características**:
- Priorizar paquetes de juegos sobre otros
- Lista específica de dominios de anuncios de gaming
- Reducir latencia al mínimo
- **Auto-activación al detectar juegos corriendo**
- **Whitelist automática para funcionalidad crítica de juegos**

### 4.3 Smart FilteringMostrar estadísticas detalladas
**Funcionalidades**:
- Gráficos de anuncios bloqueados por tiempo
- Lista de dominios bloqueados más frecuentes
- **Estadísticas detalladas por app activa**
- Uso de datos ahorrados
- **Timeline de actividad de apps con anuncios**

## 4. Funcionalidades Específicas

### 4.1 Real-time App Detection
**Propósito**: Detectar y mostrar apps activas con anuncios en tiempo real
**Características**:
- Monitoring continuo de apps en primer plano
- Correlación de tráfico DNS con apps específicas
- Scoring automático de actividad publicitaria
- Notificaciones de nueva actividad detectada
- Dashboard visual con estados de apps

**Implementación**:
```kotlin
class RealTimeAppDetection {
    fun startMonitoring()
    fun onForegroundAppChanged(packageName: String)
    fun onDnsQueryDetected(domain: String, packageName: String)
    fun updateAppActivityScore(packageName: String)
    fun notifyNewAdActivityDetected(packageName: String)
}
```

### 4.2 Gaming ModeDnsFilter] ← [PacketProcessor] ← [TunInterface]
     ↓              ↓
[DomainBlacklist] [TrafficRouter]
```

## 2. Componentes Core

### 2.1 AdBlockVpnService
**Responsabilidad**: Servicio principal VPN que maneja la interfaz TUN
**Funcionalidades**:
- Crear y gestionar interfaz TUN
- Configurar parámetros de red (DNS, rutas, etc.)
- Mantener estado de conexión VPN
- Manejo de lifecycle del servicio
- Notificaciones persistentes

**Métodos principales**:
```kotlin
class AdBlockVpnService : VpnService() {
    fun startVpn(): Boolean
    fun stopVpn()
    fun configureTunInterface(): ParcelFileDescriptor
    fun handlePacket(packet: ByteArray)
    override fun onStartCommand(): Int
    override fun onDestroy()
}
```

### 2.2 PacketProcessor
**Responsabilidad**: Procesar paquetes de red capturados por TUN
**Funcionalidades**:
- Parse de headers IP/TCP/UDP
- Identificación de tipo de tráfico
- Extracción de información relevante (IPs, puertos, dominios)
- Routing de paquetes procesados

**Métodos principales**:
```kotlin
class PacketProcessor {
    fun processPacket(packet: ByteArray): ProcessingResult
    fun parseIpHeader(packet: ByteArray): IpHeader
    fun parseTcpHeader(packet: ByteArray, offset: Int): TcpHeader
    fun parseUdpHeader(packet: ByteArray, offset: Int): UdpHeader
    fun extractPayload(packet: ByteArray): ByteArray
}
```

### 2.3 DnsFilter
**Responsabilidad**: Interceptar y filtrar consultas DNS
**Funcionalidades**:
- Parse de DNS queries
- Verificación contra blacklist de dominios
- Generación de respuestas DNS bloqueadas
- Cache de resoluciones DNS

**Métodos principales**:
```kotlin
class DnsFilter {
    fun processDnsQuery(packet: ByteArray): DnsResult
    fun isDomainBlocked(domain: String): Boolean
    fun generateBlockedResponse(query: DnsQuery): ByteArray
    fun cacheDnsResponse(domain: String, response: DnsResponse)
}
```

### 2.4 DomainBlacklist
**Responsabilidad**: Gestionar lista de dominios de anuncios
**Funcionalidades**:
- Cargar blacklist desde archivo/servidor
- Búsqueda eficiente de dominios (Bloom filter)
- Actualización automática de listas
- Categorización de dominios (gaming ads, video ads, etc.)

**Métodos principales**:
```kotlin
class DomainBlacklist {
    fun loadBlacklist(source: String): Boolean
    fun isBlocked(domain: String): Boolean
    fun addDomain(domain: String, category: AdCategory)
    fun updateBlacklist(): Boolean
    fun getBlockedDomainsCount(): Int
}
```

### 2.5 ActiveAppDetector
**Responsabilidad**: Detectar y monitorear apps activas que tienen anuncios
**Funcionalidades**:
- Detectar apps en primer plano (foreground)
- Identificar apps con tráfico de anuncios activo
- Mantener perfil de actividad publicitaria por app
- Correlacionar tráfico de red con apps específicas

**Métodos principales**:
```kotlin
class ActiveAppDetector {
    fun getCurrentForegroundApp(): String?
    fun detectAdTrafficFromApp(packageName: String, domain: String)
    fun getActiveAppsWithAds(): List<AppAdProfile>
    fun isAppActivelyShowingAds(packageName: String): Boolean
    fun updateAppAdActivity(packageName: String, adDomain: String)
    fun getAppAdProfile(packageName: String): AppAdProfile
}
```

### 2.6 TrafficRouter
**Responsabilidad**: Enrutar tráfico permitido hacia su destino
**Funcionalidades**:
- Reenvío de paquetes no bloqueados
- Manejo de conexiones TCP
- Gestión de estado de conexiones
- Optimización de routing

### 2.6 TrafficRouter
**Responsabilidad**: Enrutar tráfico permitido hacia su destino
**Funcionalidades**:
- Reenvío de paquetes no bloqueados
- Manejo de conexiones TCP
- Gestión de estado de conexiones
- Optimización de routing

**Métodos principales**:
```kotlin
class TrafficRouter {
    fun routePacket(packet: ByteArray, destination: InetAddress)
    fun establishConnection(target: SocketAddress): Socket
    fun forwardData(data: ByteArray, connection: Connection)
    fun closeConnection(connectionId: String)
}
```

### 2.7 AppProfileManager
**Responsabilidad**: Gestionar perfiles de actividad publicitaria de apps
**Funcionalidades**:
- Crear y mantener perfiles de apps con anuncios
- Calcular scores de actividad publicitaria
- Persistir datos de comportamiento de apps
- Generar estadísticas por app

**Métodos principales**:
```kotlin
class AppProfileManager {
    fun createAppProfile(packageName: String): AppAdProfile
    fun updateProfile(packageName: String, adActivity: AdActivity)
    fun getProfileByPackage(packageName: String): AppAdProfile?
    fun getAllActiveProfiles(): List<AppAdProfile>
    fun calculateAdActivityScore(packageName: String): Int
    fun cleanupInactiveProfiles()
}

data class AppAdProfile(
    val packageName: String,
    val appName: String,
    var adRequestsCount: Int = 0,
    var lastAdActivity: Long = 0,
    var detectedAdDomains: MutableSet<String> = mutableSetOf(),
    var isCurrentlyActive: Boolean = false,
    var totalAdsBlocked: Int = 0,
    var estimatedDataSaved: Long = 0
)
```

## 3. Componentes de UI

### 3.1 MainActivity
**Responsabilidad**: Interfaz principal de usuario
**Funcionalidades**:
- Toggle VPN on/off
- Mostrar estadísticas (anuncios bloqueados, tráfico, etc.)
- Configuración básica
- Solicitar permisos VPN
- Dashboard de apps activas con anuncios en tiempo real

**UI Elements**:
- Switch para activar/desactivar VPN
- Contador de anuncios bloqueados
- Indicador de estado de conexión
- Botón de configuración
- **Lista en tiempo real de apps con anuncios detectados**
- **Indicadores de actividad por app (activa/inactiva)**

### 3.2 ActiveAppsActivity
**Responsabilidad**: Vista detallada de apps con anuncios detectados
**Funcionalidades**:
- Lista completa de apps con actividad publicitaria
- Detalles por app (dominios detectados, anuncios bloqueados)
- Control individual por app (permitir/bloquear)
- Timeline de actividad publicitaria

**UI Elements**:
- Lista de apps con scoring visual (●●●○○)
- Toggle individual por app
- Detalles expandibles con dominios detectados
- Gráfico de actividad temporal
- Botón para whitelist/blacklist manual

### 3.3 ConfigurationActivity
**Responsabilidad**: Pantalla de configuración avanzada
**Funcionalidades**:
- Configurar blacklists personalizadas
- Whitelist de apps
- Configuración de DNS servers
- Modo gaming (optimizado para juegos)
- Configuración de notificaciones
- **Configuración de detección de apps activas**

### 3.4 StatisticsActivity
**Responsabilidad**: Mostrar estadísticas detalladas
**Funcionalidades**:
- Gráficos de anuncios bloqueados por tiempo
- Lista de dominios bloqueados más frecuentes
- Estadísticas por app
- Uso de datos ahorrados

## 4. Funcionalidades Específicas

### 4.1 Gaming Mode
**Propósito**: Optimizar para experiencia de gaming
**Características**:
- Priorizar paquetes de juegos sobre otros
- Lista específica de dominios de anuncios de gaming
- Reducir latencia al mínimo
- Auto-activación al detectar juegos corriendo

### 4.2 Smart Filtering
**Propósito**: Filtrado inteligente adaptativo
**Características**:
- Detectar patrones de anuncios por app
- Machine learning para identificar nuevos dominios de anuncios
- Whitelist automática para funcionalidad crítica
- Adaptación basada en comportamiento del usuario

### 4.3 Stealth Mode
**Propósito**: Evitar detección por apps
**Características**:
- Spoofing de headers para evitar detección de VPN
- Rotación de DNS servers
- Timing aleatorio en responses
- Mimicking de comportamiento de red normal

## 5. Funcionalidades de Datos

### 5.1 BlacklistManager
**Responsabilidad**: Gestión de listas de dominios bloqueados
**Funcionalidades**:
- Carga desde múltiples fuentes (local, remoto)
- Merge de múltiples blacklists
- Categorización por tipo de anuncio
- Versionado y sincronización

### 5.2 StatisticsCollector
**Responsabilidad**: Recolectar y almacenar estadísticas
**Funcionalidades**:
- Contador de anuncios bloqueados
- Tracking de dominios más frecuentes
- Medición de datos ahorrados
- Performance metrics (latencia, CPU usage)

### 5.3 ConfigurationManager
**Responsabilidad**: Gestionar configuración de la app
**Funcionalidades**:
- Persistencia de configuración
- Import/export de configuraciones
- Configuración por app individual
- Backup y restore de settings

## 6. Servicios de Background

### 6.1 BlacklistUpdateService
**Propósito**: Actualizar blacklists automáticamente
**Frecuencia**: Diaria/Semanal
**Funcionalidades**:
- Download de nuevas versiones de blacklists
- Merge con configuración local
- Notificación de nuevos dominios detectados

### 6.2 PerformanceMonitorService
**Propósito**: Monitorear performance del sistema
**Funcionalidades**:
- Medir latencia agregada por el filtrado
- Detectar apps que no funcionan con VPN
- Optimización automática de parámetros
- Alertas de performance issues

## 7. Integraciones Externas

### 7.1 Blacklist Providers
**Fuentes de datos**:
- AdBlock Plus filter lists
- uBlock Origin filters
- Gaming-specific ad domain lists
- Custom community lists

### 7.2 Analytics (Opcional)
**Para mejora del producto**:
- Dominios de anuncios más comunes (anonimizado)
- Effectiveness metrics
- Crash reporting
- Performance benchmarks

## 8. Arquitectura de Datos

### Base de datos local (SQLite):
```sql
-- Tabla de dominios bloqueados
CREATE TABLE blocked_domains (
    id INTEGER PRIMARY KEY,
    domain TEXT UNIQUE,
    category TEXT,
    blocked_count INTEGER DEFAULT 0,
    last_blocked TIMESTAMP
);

-- Tabla de estadísticas por app
CREATE TABLE app_statistics (
    package_name TEXT PRIMARY KEY,
    app_name TEXT,
    ads_blocked INTEGER DEFAULT 0,
    data_saved INTEGER DEFAULT 0,
    last_activity TIMESTAMP,
    is_currently_active BOOLEAN DEFAULT FALSE,
    ad_activity_score INTEGER DEFAULT 0,
    detected_ad_domains TEXT, -- JSON array de dominios
    first_detected TIMESTAMP,
    total_sessions INTEGER DEFAULT 0
);

-- Tabla de actividad de apps en tiempo real
CREATE TABLE app_activity_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    package_name TEXT,
    activity_type TEXT, -- 'foreground', 'background', 'ad_request', 'ad_blocked'
    domain TEXT,
    timestamp TIMESTAMP,
    FOREIGN KEY (package_name) REFERENCES app_statistics(package_name)
);

-- Tabla de configuración
CREATE TABLE configuration (
    key TEXT PRIMARY KEY,
    value TEXT,
    modified TIMESTAMP
);
```

## 9. Próximos pasos de implementación
1. **Implementar ActiveAppDetector para detección de apps en tiempo real**
2. Implementar AdBlockVpnService básico
3. Crear PacketProcessor con DNS filtering
4. **Implementar AppProfileManager para gestión de perfiles de apps**
5. Implementar DomainBlacklist con Bloom filter
6. **Crear UI con dashboard de apps activas (ActiveAppsActivity)**
7. Crear UI básica con toggle VPN
8. **Agregar sistema de scoring y estadísticas por app**
9. Optimizar para gaming performance
10. Testing con juegos populares y medición de detección accuracy

---

**Actualizado:** 5 de septiembre de 2025
