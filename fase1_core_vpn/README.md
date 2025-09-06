# FASE 1: Core VPN Service - README

## Objetivo de la Fase 1
Crear el servicio VPN básico que pueda interceptar todo el tráfico del dispositivo y establecer la base para el sistema de filtrado.

## Componentes de esta fase:

### 1. [AdBlockVpnService](./adblock_vpn_service.md)
- Servicio principal VPN heredando de VpnService
- Configuración de interfaz TUN
- Manejo básico de paquetes de red
- Lifecycle del servicio

### 2. [Permisos y Configuración](./permisos_config.md)
- Permisos en AndroidManifest.xml
- Solicitud de permisos VPN al usuario
- Configuración básica de red

### 3. [UI Básica](./ui_basica.md)
- MainActivity con toggle VPN
- Indicadores de estado
- Manejo de intents VPN

## Criterios de Éxito
- [x] VPN se puede activar/desactivar desde la UI
- [x] Interfaz TUN funcional intercepta tráfico
- [x] Paquetes básicos se pueden leer (sin filtrar aún)
- [x] No crashes y manejo correcto de lifecycle
- [x] Notificación persistente cuando VPN está activa

## Dependencias
- **Externas**: Ninguna (solo Android SDK)
- **Internas**: Ninguna

## Tiempo Estimado: 1-2 semanas

## Próximo Paso
Una vez completada esta fase, proceder a **Fase 2: Sistema de Filtrado DNS**

---

**Estado**: ⏳ Pendiente  
**Progreso**: 0/3 componentes  
**Fecha inicio**: TBD  
**Fecha fin estimada**: TBD
