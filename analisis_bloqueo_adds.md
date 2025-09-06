# Análisis: Bloqueo de anuncios en apps Android

## 1. ¿Cómo funcionan los anuncios en Android?
- Los anuncios en apps Android suelen integrarse mediante SDKs de publicidad (AdMob, Facebook Audience Network, Unity Ads, etc.).
- Los SDKs se comunican con servidores externos para descargar y mostrar anuncios.
- Los anuncios pueden ser banners, intersticiales, videos recompensados, etc.
- Normalmente requieren acceso a Internet para funcionar.

## 2. Opciones para bloquear anuncios en otras apps
- **No es posible bloquear anuncios de otras apps directamente desde una app normal** por restricciones de seguridad de Android.
- Opciones viables:
  - **VPN local**: Crear una app VPN que filtre el tráfico y bloquee dominios de anuncios.
  - **Host local**: Modificar el archivo hosts (requiere root) para bloquear dominios de anuncios.
  - **Acceso root**: Usar permisos root para manipular el tráfico o modificar apps.
  - **Firewall local**: Apps que filtran el tráfico de red y bloquean anuncios (requiere VPN o root).
  - **Modificación de apps**: Reempaquetar apps para eliminar SDKs de anuncios (no recomendado, ilegal y poco práctico).

## 3. Consideraciones legales y éticas
- Bloquear anuncios puede violar términos de servicio de apps y de Google Play.
- Muchas apps dependen de los ingresos por anuncios para ser gratuitas.
- Publicar una app que bloquee anuncios puede causar problemas legales y de distribución.

## 4. Alternativas legales
- Ofrecer recomendaciones de apps sin anuncios.
- Crear apps que ayuden a gestionar el tiempo de uso o la distracción por anuncios.
- Ofrecer una VPN/firewall para bloquear trackers y proteger la privacidad (no enfocado solo en anuncios).

## 5. Análisis profundo: VPN local para bloqueo de anuncios

### ¿Cómo funciona una VPN local para bloquear anuncios?
- **VPN local**: No conecta a un servidor externo, sino que crea una interfaz VPN local en el dispositivo.
- **Filtrado de tráfico**: Intercepta todas las conexiones de red del dispositivo.
- **Lista de dominios bloqueados**: Mantiene una base de datos de dominios de anuncios conocidos.
- **Resolución DNS**: Cuando una app intenta conectarse a un dominio de anuncios, la VPN lo bloquea o redirige.

### Anuncios de video intersticiales (después de niveles)
Estos anuncios son especialmente molestos porque:
- **Timing perfecto**: Aparecen justo después de completar un nivel, cuando el jugador está más enganchado
- **Duración forzada**: Videos de 15-30 segundos, muchas veces no saltables
- **Interrupción del flow**: Rompen la inmersión del juego
- **SDKs especializados**: Unity Ads, AdMob Video, Vungle, IronSource, etc.
- **Reward mechanism**: Algunos ofrecen recompensas por ver el video completo

### Análisis técnico del flujo de anuncios:
1. **Trigger**: App detecta final de nivel
2. **SDK call**: Solicita anuncio al SDK de publicidad
3. **DNS query**: SDK consulta dominio del servidor de anuncios
4. **Video download**: Descarga el contenido del video (o usa cache)
5. **Display**: Muestra el anuncio en overlay sobre el juego

### Dominios específicos por SDK:

#### Unity Ads
- `ads.unity3d.com`
- `unityads.unity3d.com`
- `ads-api.unity3d.com`
- `config.unityads.unity3d.com`

#### Google AdMob Video
- `googleads.g.doubleclick.net`
- `pagead2.googlesyndication.com`
- `tpc.googlesyndication.com`
- `video-ad-stats.googlesyndication.com`

#### Vungle
- `ads.api.vungle.com`
- `config.vungle.com`
- `cdn-lb.vungle.com`

#### IronSource
- `init-mobile.ironsrc.com`
- `mobileads.ironsrc.com`
- `rv-gateway.ironsrc.com`

### Implementación técnica VPN

#### Componentes principales:
1. **VpnService**: Clase base de Android para servicios VPN
2. **TUN interface**: Interfaz de red virtual para capturar todo el tráfico
3. **Packet Parser**: Analiza paquetes IP/TCP/UDP
4. **DNS Interceptor**: Captura y filtra consultas DNS
5. **Domain Blacklist**: Base de datos de dominios de anuncios
6. **Traffic Router**: Decide qué tráfico permitir/bloquear

#### Flujo de filtrado:
1. **Captura**: TUN interface captura todos los paquetes
2. **Análisis**: Parser extrae información del paquete (destino, tipo, etc.)
3. **Decisión**: Compara contra blacklist de dominios
4. **Acción**: Bloquea o permite el paquete
5. **Routing**: Reenvía paquetes permitidos al destino real

### Ventajas específicas para gaming:
- **No root**: Funciona sin permisos especiales
- **Selectivo**: Puede bloquear solo anuncios, no todo el tráfico
- **Gaming-friendly**: Puede priorizar tráfico de juego sobre anuncios
- **Offline capability**: Funciona incluso sin conexión (para dominios conocidos)

### Desafíos técnicos específicos:

#### Performance
- **Latencia**: Cada paquete debe ser procesado
- **CPU usage**: Parsing constante de paquetes
- **Memory**: Mantener blacklists y estado de conexiones
- **Battery**: Procesamiento continuo consume batería

#### Evasión de detección
- **VPN detection**: Algunos juegos detectan VPNs y no funcionan
- **IP-based ads**: Anuncios que usan IPs directas en lugar de dominios
- **Encrypted DNS**: DoH/DoT pueden bypassear el filtrado DNS
- **SDK updates**: Nuevos dominios aparecen constantemente

#### Configuración
- **User control**: Permitir activar/desactivar por app
- **Gaming mode**: Modo específico que prioriza rendimiento
- **Whitelist management**: Permitir anuncios de apps específicas
- **Update mechanism**: Actualizar blacklists automáticamente

## 6. Investigación: Librerías de Packet Parsing para Android

### Opciones de librerías para análisis de paquetes:

#### 1. **pcap4j** (Java/Kotlin)
- **Descripción**: Librería Java para captura y análisis de paquetes de red
- **Ventajas**: 
  - API limpia y bien documentada
  - Soporte completo para protocolos TCP/UDP/IP
  - Parsing de headers de paquetes
  - Compatible con Android
- **Desventajas**:
  - Puede ser pesada para dispositivos móviles
  - Requiere permisos especiales
- **Uso típico**: `packet.get(IpV4Packet.class).getHeader().getDstAddr()`

#### 2. **Netty** (Framework de red)
- **Descripción**: Framework asíncrono para aplicaciones de red
- **Ventajas**:
  - Alto rendimiento
  - Manejo asíncrono de conexiones
  - Decodificadores integrados para protocolos
- **Desventajas**:
  - Más complejo de implementar
  - Overhead para casos simples
- **Uso**: Ideal para crear proxies y túneles

#### 3. **OkHttp + Interceptors** (Simplificado)
- **Descripción**: Interceptar requests HTTP/HTTPS a nivel de aplicación
- **Ventajas**:
  - Más liviano que packet parsing completo
  - Enfoque en nivel de aplicación
  - Fácil de implementar
- **Desventajas**:
  - Solo funciona para HTTP/HTTPS
  - No captura todo el tráfico
- **Limitación**: No sirve para VPN completa, pero útil para proxy HTTP

#### 4. **Implementación nativa con ByteBuffers**
- **Descripción**: Parsing manual usando ByteBuffer de Java
- **Ventajas**:
  - Control total sobre el proceso
  - Máximo rendimiento
  - Sin dependencias externas
- **Desventajas**:
  - Mucho trabajo manual
  - Propenso a errores
  - Necesitas implementar parsing de cada protocolo

### Análisis específico para VPN Android:

#### Estructura típica de paquete IP:
```
[IP Header (20 bytes)] [TCP/UDP Header (8-20 bytes)] [Data]
```

#### Campos críticos para filtrado de anuncios:
- **IP Destination**: Para identificar servidores de anuncios
- **DNS Queries**: Para interceptar resoluciones de dominios
- **HTTP Host headers**: Para identificar requests a dominios de anuncios
- **SNI (Server Name Indication)**: Para HTTPS

### Recomendación específica para nuestro caso:

#### **Enfoque híbrido recomendado:**
1. **DNS Filtering** (Nivel 1 - Más eficiente)
   - Interceptar queries DNS usando parsing simple de ByteBuffer
   - Bloquear resoluciones a dominios de anuncios conocidos
   - 90% de efectividad con mínimo impacto en performance

2. **HTTP Host filtering** (Nivel 2 - Backup)
   - Para casos donde DNS filtering no funciona
   - Usar parsing básico de headers HTTP
   - Identificar requests a servidores de anuncios

3. **IP-based filtering** (Nivel 3 - Último recurso)
   - Mantener lista de IPs de servidores de anuncios conocidos
   - Para casos donde usan IPs directas

### Implementación práctica sugerida:

#### Para DNS parsing (más crítico):
```kotlin
// Estructura DNS query básica
// [Header (12 bytes)] [Question] [Answer] [Authority] [Additional]
fun parseDnsQuery(packet: ByteArray): String? {
    // Extraer domain name del DNS query
    // Comparar contra blacklist
    // Return domain si es query, null si no es DNS
}
```

#### Para HTTP Host parsing:
```kotlin
fun parseHttpHost(packet: ByteArray): String? {
    // Buscar "Host: " header en HTTP request
    // Extraer hostname
    // Comparar contra blacklist de dominios de anuncios
}
```

### Librerías específicas recomendadas:

#### 1. **dnsjava** (Para DNS parsing específico)
- Librería especializada en DNS
- Ligera y eficiente
- Ideal para parsing de queries DNS

#### 2. **Parsing manual con ByteBuffer** (Para IP/TCP headers)
- Implementación custom para máximo control
- Solo parsear campos necesarios (no toda la estructura)

#### 3. **Gson/Jackson** (Para configuración)
- Para cargar/guardar blacklists de dominios
- Configuración de reglas de filtrado

### Consideraciones de rendimiento:

#### Optimizaciones críticas:
- **Cache de dominios**: Evitar re-parsing de dominios conocidos
- **Bloom filters**: Para verificación rápida de blacklists grandes
- **Async processing**: Procesar paquetes en background thread
- **Batch processing**: Procesar múltiples paquetes juntos
- **Early exit**: Detectar tipo de paquete rápidamente y salir si no es relevante

## 7. Estados de Apps y Detección de Tráfico

### ¿Las apps deben estar abiertas para bloquear anuncios?

#### **Respuesta corta: SÍ, las apps deben estar activas/abiertas**

### Análisis del comportamiento de apps:

#### **Apps en primer plano (Foreground)**
- **Estado**: App visible y activa
- **Tráfico de anuncios**: ALTO - Descarga activa de anuncios
- **Timing típico**: 
  - Anuncios intersticiales después de acciones (completar nivel, morir, etc.)
  - Banners que se refrescan cada 30-60 segundos
  - Videos reward al solicitar el usuario
- **Identificación**: Fácil - mucho tráfico hacia dominios de anuncios

#### **Apps en background (Background)**
- **Estado**: App en memoria pero no visible
- **Tráfico de anuncios**: MÍNIMO o NULO
- **Comportamiento**:
  - Android limita el tráfico de red en background
  - SDKs de anuncios pausan requests automáticamente
  - Solo traffic de analytics/telemetría ocasional
- **Identificación**: Muy poco tráfico, difícil de detectar

#### **Apps cerradas (Terminated)**
- **Estado**: App no está en memoria
- **Tráfico de anuncios**: CERO
- **Comportamiento**: Sin procesos = sin tráfico de red
- **Identificación**: Imposible detectar (no hay tráfico)

### Cómo reconocer apps que van a ser afectadas:

#### **Método 1: Detección por tráfico DNS (Recomendado)**
```kotlin
// Cuando una app hace request a dominios de anuncios
fun detectAdTraffic(dnsQuery: String, packageName: String) {
    if (isAdDomain(dnsQuery)) {
        recordAppWithAds(packageName)
        // Esta app tiene anuncios y está activa
    }
}
```

**Ventajas**:
- Detección en tiempo real
- Solo identifica apps realmente activas con anuncios
- Mínimo overhead

#### **Método 2: Análisis de apps instaladas + SDKs**
```kotlin
fun scanInstalledAppsForAdSDKs() {
    val installedApps = packageManager.getInstalledPackages(0)
    for (app in installedApps) {
        if (hasAdSDKs(app)) {
            potentialAdApps.add(app.packageName)
        }
    }
}
```

**Cómo detectar SDKs en APKs**:
- Buscar clases conocidas: `com.google.android.gms.ads`
- Unity Ads: `com.unity3d.ads`
- Facebook: `com.facebook.ads`
- IronSource: `com.ironsource`

**Limitaciones**:
- Requiere analizar APKs (costoso)
- Solo indica potencial, no uso real
- No distingue entre apps activas/inactivas

#### **Método 3: Monitoring de procesos activos**
```kotlin
fun getActiveAppsWithPotentialAds(): List<String> {
    val activeApps = getRunningProcesses()
    return activeApps.filter { hasAdSDKs(it) }
}
```

### Timing crítico para detección:

#### **Momentos de mayor tráfico de anuncios**:
1. **App launch**: Initial ad requests al abrir app
2. **Level completion**: Anuncios intersticiales típicos
3. **User actions**: Reward videos, entre pantallas
4. **Periodic refresh**: Banners que se actualizan
5. **App resume**: Cuando vuelve de background

#### **Patrón típico de tráfico**:
```
App Launch → DNS queries (googleads, unity3d, etc.) → Download ad content → Display
     ↓
Gameplay → Trigger event → DNS query → Ad display
     ↓
Background → Minimal/zero ad traffic
```

### Implementación práctica para reconocimiento:

#### **Sistema de scoring por app**:
```kotlin
class AppAdProfile {
    val packageName: String
    var adRequestsCount: Int = 0
    var lastAdActivity: Long = 0
    var detectedAdDomains: Set<String> = emptySet()
    var isCurrentlyActive: Boolean = false
    
    fun getAdActivityScore(): Int {
        // Score basado en frecuencia y recencia de ad requests
        val recencyScore = if (isRecentlyActive()) 10 else 0
        val frequencyScore = min(adRequestsCount / 10, 10)
        return recencyScore + frequencyScore
    }
}
```

#### **Dashboard de apps detectadas**:
```
🎮 Candy Crush Saga     [●●●●●] High ad activity
🏃 Subway Surfers       [●●●○○] Medium ad activity  
📱 WhatsApp            [○○○○○] No ads detected
🎯 PUBG Mobile         [●●○○○] Low ad activity (premium?)
```

### Optimizaciones importantes:

#### **Detección inteligente**:
- **Whitelist automática**: Apps sin anuncios después de X tiempo de uso
- **Learning mode**: Detectar patrones específicos por app
- **Gaming detection**: Reconocer cuando se están jugando juegos
- **Power management**: Reducir monitoring cuando batería baja

#### **Privacy considerations**:
- **No logging de contenido**: Solo dominios, no datos personales
- **Local processing**: Todo el analysis en el dispositivo
- **User control**: Permitir exclude apps manualmente

### Estados de la VPN y detección:

#### **VPN activa + App activa = Máxima efectividad**
- Intercepta todo el tráfico de anuncios
- Puede medir impacto real del bloqueo
- Estadísticas precisas

#### **VPN activa + App en background = Efectividad parcial**
- Poco tráfico que interceptar
- Principalmente analytics y telemetría
- Impacto mínimo en user experience

#### **VPN inactiva = Sin protección**
- No puede detectar ni bloquear anuncios
- Apps funcionan normalmente con anuncios

## 8. Análisis: ¿Necesitamos servicios en la nube?

### **Respuesta corta: NO para funcionalidad core, SÍ para features avanzadas**

### Funcionalidad core que NO requiere cloud:
- ✅ **VPN Service**: Completamente local
- ✅ **DNS Filtering**: Procesa todo en el dispositivo
- ✅ **App Detection**: Solo requiere APIs locales de Android
- ✅ **Blacklists básicas**: Se pueden incluir en assets de la app
- ✅ **Estadísticas locales**: SQLite es suficiente

### Servicios cloud que podrían ser útiles:

#### **1. Firebase Remote Config** 📡
**Utilidad**: Actualizar blacklists sin update de app
**Ventajas**:
- Actualizar dominios de anuncios nuevos instantly
- A/B testing de diferentes configuraciones
- Kill switch remoto si algo sale mal
**Desventajas**:
- Dependencia de internet para updates
- Complejidad adicional
- Potencial privacy concern

#### **2. Firebase Analytics** 📊
**Utilidad**: Métricas de efectividad del bloqueo
**Ventajas**:
- Entender qué dominios son más bloqueados
- Medir effectiveness por tipo de app
- Detectar nuevos patrones de anuncios
**Desventajas**:
- Privacy implications severas
- Aumenta complejidad significativamente
- Potencial violación de términos de Google Play

#### **3. Firebase Crashlytics** 🐛
**Utilidad**: Crash reporting y debugging
**Ventajas**:
- Detectar crashes en dispositivos reales
- Performance monitoring
- Stack traces detallados
**Desventajas**:
- Aumenta tamaño de app
- Dependencia adicional

#### **4. Cloud Functions** ⚡
**Utilidad**: Procesar blacklists comunitarias
**Ventajas**:
- Merge automático de múltiples fuentes
- Machine learning para detectar nuevos ad domains
- Community-driven blacklists
**Desventajas**:
- Costo operacional
- Complejidad arquitectural significativa

### **Recomendación por fases:**

#### **Fase 1-3 (MVP): 100% Local**
```
NO cloud services
- Blacklists estáticas en assets
- Todo el processing local
- Configuración local SQLite
- Zero dependencies externas
```

**Ventajas**:
- ✅ Funciona offline
- ✅ Zero privacy concerns
- ✅ Máxima velocidad
- ✅ Simplicidad
- ✅ No costos operacionales

#### **Fase 4-6 (Avanzado): Cloud Opcional**
```
Firebase Remote Config SOLAMENTE
- Para updates de blacklists
- Configuración A/B testing
- Kill switch de emergencia
```

**Implementación**:
```kotlin
class CloudBlacklistUpdater {
    private val remoteConfig = Firebase.remoteConfig
    
    fun updateBlacklists() {
        // Fallback a local si cloud falla
        remoteConfig.fetchAndActivate()
            .addOnSuccessListener { 
                val newDomains = remoteConfig.getString("gaming_ad_domains")
                mergeWithLocalBlacklist(newDomains)
            }
            .addOnFailureListener {
                // Continuar con blacklists locales
                Log.w("Could not update blacklists, using local")
            }
    }
}
```

### **Servicios cloud que DEFINITIVAMENTE evitar:**

#### **❌ Analytics detallados**
- Trackear qué apps usa el usuario es invasivo
- Potencial violación de privacy
- Google Play puede rechazar la app

#### **❌ Cloud processing de tráfico**
- Enviar DNS queries al cloud es privacy nightmare
- Latencia inaceptable para VPN
- Costos prohibitivos

#### **❌ User accounts / Authentication**
- Innecesario para ad blocking
- Añade complejidad sin beneficio
- Barrier de entrada para usuarios

### **Análisis costo/beneficio:**

#### **Sin cloud (Recomendado para MVP)**:
- **Complejidad**: 📊 Baja
- **Privacy**: 🔒 Excelente
- **Performance**: ⚡ Máximo
- **Costos**: 💰 Zero
- **Maintenance**: 🛠️ Mínimo

#### **Con Firebase Remote Config**:
- **Complejidad**: 📊 Media
- **Privacy**: 🔒 Buena (solo config, no user data)
- **Performance**: ⚡ Bueno
- **Costos**: 💰 Muy bajo (~$0)
- **Maintenance**: 🛠️ Medio

#### **Con analytics completo**:
- **Complejidad**: 📊 Alta
- **Privacy**: 🔒 Problemática
- **Performance**: ⚡ Degradado
- **Costos**: 💰 Variable
- **Maintenance**: 🛠️ Alto

### **Decisión recomendada:**

#### **Fase MVP (1-3): Zero Cloud**
- Enfocarse en funcionalidad core
- Blacklists estáticas bien curadas
- Updates via app updates regulares

#### **Post-MVP: Remote Config únicamente**
- Solo para updates críticos de blacklists
- Configuración A/B testing
- Emergency kill switches

#### **Nunca agregar:**
- User analytics detallados
- Cloud processing de tráfico
- User accounts

---

**Actualizado:** 5 de septiembre de 2025

---

**Actualizado:** 5 de septiembre de 2025
