# 🏗️ Arquitectura del Sistema - Ad Block VPN

## 📐 **Arquitectura General**

```
┌─────────────────────────────────────────────────────────────┐
│                        USER INTERFACE                       │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────┐  │
│  │   MainActivity  │  │ Statistics UI   │  │ Config UI   │  │
│  │   (VPN Toggle)  │  │  (Dashboard)    │  │ (Profiles)  │  │
│  └─────────────────┘  └─────────────────┘  └─────────────┘  │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌────────────────────────────────────────────────────────────────┐
│                      VPN MANAGER                               │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │              AdBlockVpnService                            │ │
│  │  ┌─────────────────┐  ┌─────────────────────────────────┐ │ │
│  │  │   TUN Interface │  │    Packet Processing Loop       │ │ │
│  │  │   (Network      │  │    (Threading & Queue)          │ │ │
│  │  │   Interception) │  │                                 │ │ │
│  │  └─────────────────┘  └─────────────────────────────────┘ │ │
│  └───────────────────────────────────────────────────────────┘ │
└────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                 SMART FILTERING ENGINE                      │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────┐  │
│  │ ActiveApp       │  │  App Profile    │  │ Contextual  │  │
│  │ Detector        │  │  Manager        │  │ Filter      │  │
│  │ (Real-time)     │  │ (Profiles/      │  │ Logic       │  │
│  │                 │  │  Preferences)   │  │             │  │
│  └─────────────────┘  └─────────────────┘  └─────────────┘  │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                   DNS FILTERING LAYER                       │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────┐  │
│  │ DNS Packet      │  │ Domain          │  │ DNS Filter  │  │
│  │ Parser          │  │ Blacklist       │  │ Engine      │  │
│  │ (UDP Analysis)  │  │ Manager         │  │ (Decision   │  │
│  │                 │  │ (Bloom Filter)  │  │  Engine)    │  │
│  └─────────────────┘  └─────────────────┘  └─────────────┘  │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                      NETWORK LAYER                          │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────┐  │
│  │   Allow         │  │      Block      │  │   NXDOMAIN  │  │
│  │  (Forward)      │  │   (Drop/Log)    │  │  Response   │  │
│  └─────────────────┘  └─────────────────┘  └─────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

## 🔄 **Flujo de Datos**

### **1. Interceptación de Tráfico**
```
Device Network Traffic → TUN Interface → Packet Queue → Processing Loop
```

### **2. Análisis Inteligente**
```
Raw Packet → Smart Filtering Engine → App Detection → Profile Selection
```

### **3. Filtrado DNS**
```
DNS Query → Packet Parser → Domain Extraction → Blacklist Check → Decision
```

### **4. Respuesta**
```
Allow: Forward Packet → Network
Block: Generate NXDOMAIN → Log Stats
```

## 🧩 **Componentes Detallados**

### **📱 ActiveAppDetector**
```kotlin
class ActiveAppDetector {
    - UsageStatsManager (Android 5.0+)
    - ActivityManager (Fallback)
    - App Cache (ConcurrentHashMap)
    - Gaming Apps Detection
    - Categories (Gaming, Social, Browser, Media)
}
```

### **⚙️ AppProfileManager**
```kotlin
class AppProfileManager {
    - FilteringLevel (Disabled, Conservative, Balanced, Aggressive)
    - Per-App Profiles (Custom whitelist/blacklist)
    - SharedPreferences Persistence
    - Default Profiles by Category
}
```

### **🧠 SmartFilteringEngine**
```kotlin
class SmartFilteringEngine {
    - Real-time App Detection (Coroutines)
    - Contextual Filtering Logic
    - Profile Application
    - Advanced Statistics
    - Gaming Mode Integration
}
```

### **🔍 DnsFilterEngine**
```kotlin
class DnsFilterEngine {
    - Packet Processing Pipeline
    - Blacklist Integration
    - Decision Cache (LRU)
    - Statistics Collection
    - Error Handling
}
```

### **🚫 DomainBlacklistManager**
```kotlin
class DomainBlacklistManager {
    - Gaming-focused Domains
    - Bloom Filter (O(1) lookup)
    - Wildcard Support
    - Category Classification
    - Dynamic Loading
}
```

## 📊 **Patterns de Diseño Utilizados**

### **🔍 Observer Pattern**
- `VpnManager` → `MainActivity` (Estado VPN)
- `SmartFilteringEngine` → `ServiceStatistics` (Métricas)

### **🏭 Factory Pattern**
- `AppProfileManager` → Perfiles por defecto
- `DnsFilterEngine` → Decisiones de filtrado

### **💾 Singleton Pattern**
- `AdBlockVpnService` → Instancia única del servicio
- `ActiveAppDetector` → Cache global de apps

### **🔄 Strategy Pattern**
- `FilteringLevel` → Diferentes estrategias de filtrado
- `AppCategory` → Perfiles específicos por tipo

### **🚀 Async/Await Pattern**
- `SmartFilteringEngine` → Detección de apps con Coroutines
- `VpnService` → Procesamiento de paquetes en threads

## 🛡️ **Seguridad y Performance**

### **🔒 Seguridad**
- **Permisos mínimos**: Solo los necesarios para VPN y detección de apps
- **Input validation**: Validación de paquetes DNS
- **Error isolation**: Excepciones no afectan el VPN core
- **No data leakage**: Todo el procesamiento es local

### **⚡ Performance**
- **Bloom Filters**: Verificación O(1) para dominios
- **LRU Cache**: Cache de decisiones frecuentes
- **Async Processing**: No bloquea el main thread
- **Memory Management**: Cleanup automático de cache

### **📈 Escalabilidad**
- **Modular Design**: Componentes independientes
- **Plugin Architecture**: Fácil agregar nuevos filtros
- **Configuration Driven**: Perfiles modificables sin código
- **Extensible Categories**: Nuevas categorías de apps/ads

## 🎯 **Gaming Mode Especializado**

### **🎮 Detección de Gaming Apps**
```kotlin
Gaming Apps Detection:
├── Known Games List (15+ populares)
├── Package Name Patterns
├── Category API (Android 8.0+)
└── Heuristic Analysis (keywords)
```

### **🔥 Filtrado Agresivo para Gaming**
```kotlin
Gaming Filter Strategy:
├── Unity Ads Domains
├── AdMob Gaming Networks  
├── IronSource Domains
├── Vungle Video Ads
└── Custom Gaming Blacklist
```

## 📋 **Estadísticas y Monitoring**

### **📊 ServiceStatistics**
```kotlin
data class ServiceStatistics {
    - isRunning: Boolean
    - packetsProcessed: Long
    - adsBlocked: Long
    - dnsQueries: Long
    - blockRate: Double
    - currentActiveApp: String?
    - gamingAppPackets: Long
    - profileBasedBlocks: Long
}
```

### **📈 SmartFilteringStatistics**
```kotlin
data class SmartFilteringStatistics {
    - totalPacketsProcessed: AtomicLong
    - packetsBlockedByProfile: AtomicLong
    - appChanges: AtomicLong
    - topActiveApps: List<AppActivityRecord>
    - categoryBreakdown: Map<Category, Long>
}
```

## 🔄 **Thread Management**

### **🧵 Threading Architecture**
```
Main Thread:
├── UI Updates (MainActivity)
├── VPN State Management
└── User Interactions

Background Threads:
├── Packet Processing Loop (VPN Service)
├── App Detection (Coroutines)
├── DNS Filtering (Thread-safe)
└── Statistics Collection

I/O Threads:
├── SharedPreferences (Profile persistence)
├── Logging Operations
└── Network Operations (TUN interface)
```

## 🎯 **Próximas Extensiones (Fase 4+)**

### **📊 UI Dashboard**
- Real-time app monitoring
- Interactive statistics
- Profile configuration
- Performance graphs

### **⚙️ Advanced Configuration**
- Custom domain lists
- Whitelist management
- Filter sensitivity tuning
- Export/import profiles

### **🔍 Analytics**
- Usage patterns
- Effectiveness metrics
- App behavior analysis
- Performance monitoring

---

**Arquitectura actualizada**: 5 de septiembre de 2025  
**Versión**: 3.0 (Post-Smart Filtering)  
**Estado**: ✅ Completamente implementada y funcional
