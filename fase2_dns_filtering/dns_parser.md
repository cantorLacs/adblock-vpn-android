# DNS Packet Parser - Checklist de Implementación

## 📋 **Tareas de Implementación**

### Core DNS parsing
- [ ] Crear clase `DnsPacketParser` para análisis de paquetes DNS
- [ ] Implementar parsing de DNS header (12 bytes)
- [ ] Implementar parsing de DNS questions
- [ ] Implementar parsing de DNS answers (para responses)
- [ ] Validación de formato de paquetes DNS

### Identificación de paquetes
- [ ] Detectar si un paquete UDP es DNS (puerto 53)
- [ ] Distinguir entre DNS query y DNS response
- [ ] Extraer domain name de DNS queries
- [ ] Manejar domain name compression en DNS

### Generación de respuestas
- [ ] Crear respuestas DNS bloqueadas (NXDOMAIN)
- [ ] Crear respuestas DNS con IP local (127.0.0.1)
- [ ] Mantener transaction ID correcto
- [ ] Generar respuesta con formato válido

### Optimizaciones
- [ ] Cache de parseo para dominios frecuentes
- [ ] Validación rápida de tipo de paquete
- [ ] Early exit para paquetes no-DNS
- [ ] Memory pooling para ByteBuffers

## 🔧 **Detalles Técnicos**

### Estructura DNS packet
```
DNS Header (12 bytes):
[ID 2b][Flags 2b][Questions 2b][Answers 2b][Authority 2b][Additional 2b]

DNS Question:
[Name variable][Type 2b][Class 2b]
```

### Core parsing class
```kotlin
class DnsPacketParser {
    fun isDnsPacket(packet: ByteArray, protocol: Int, destPort: Int): Boolean
    fun parseDnsQuery(packet: ByteArray): DnsQuery?
    fun extractDomainName(packet: ByteArray, offset: Int): String
    fun generateBlockedResponse(query: DnsQuery): ByteArray
    fun generateRedirectResponse(query: DnsQuery, targetIp: String): ByteArray
}

data class DnsQuery(
    val transactionId: Int,
    val domain: String,
    val queryType: Int,
    val queryClass: Int
)
```

### Domain name extraction
```kotlin
private fun extractDomainName(packet: ByteArray, offset: Int): String {
    val domain = StringBuilder()
    var currentOffset = offset
    
    while (currentOffset < packet.size) {
        val length = packet[currentOffset].toInt() and 0xFF
        if (length == 0) break
        
        if (domain.isNotEmpty()) domain.append('.')
        
        currentOffset++
        val label = String(packet, currentOffset, length)
        domain.append(label)
        currentOffset += length
    }
    
    return domain.toString()
}
```

## 📝 **Testing**

### Tests unitarios
- [ ] Test de parsing de DNS header válido
- [ ] Test de extracción de domain name
- [ ] Test de detección de tipo de paquete
- [ ] Test de generación de respuestas bloqueadas
- [ ] Test de manejo de paquetes malformados

### Tests con datos reales
- [ ] Capturar paquetes DNS reales para testing
- [ ] Test con dominios complejos (subdominios largos)
- [ ] Test con diferentes tipos de queries (A, AAAA, MX)
- [ ] Test con domain name compression

### Tests de performance
- [ ] Benchmark de parsing speed
- [ ] Test de memory usage
- [ ] Test con volumen alto de paquetes
- [ ] Test de cache effectiveness

## 🐛 **Debugging**

### Logs importantes
- [ ] Log de paquetes DNS detectados
- [ ] Log de dominios extraídos
- [ ] Log de respuestas generadas
- [ ] Log de errores de parsing

### Herramientas de debugging
- [ ] Hex dump de paquetes problemáticos
- [ ] Validador de formato DNS
- [ ] Comparación con herramientas estándar (dig, nslookup)

## ✅ **Criterios de Aceptación**

- [ ] Detecta correctamente paquetes DNS en tráfico UDP
- [ ] Extrae domain names correctamente de DNS queries
- [ ] Genera respuestas DNS válidas para bloqueo
- [ ] Maneja apropiadamente paquetes malformados
- [ ] Performance aceptable (< 1ms por paquete)
- [ ] No hay memory leaks en processing continuo

## 🚀 **Optimizaciones Avanzadas**

### Performance críticas
- [ ] Pre-allocate ByteBuffers para evitar GC
- [ ] Usar bit operations para parsing rápido
- [ ] Implementar domain name cache con TTL
- [ ] Batch processing de múltiples paquetes

### Robustez
- [ ] Manejar domain name compression (RFC 1035)
- [ ] Soporte para diferentes tipos de DNS queries
- [ ] Validación de bounds para evitar crashes
- [ ] Fallback graceful para casos edge

## 🔄 **Estado**

**Progreso**: 0/28 tareas  
**Estado**: ⏳ Pendiente  
**Dependencias**: Fase 1 completada  
**Asignado a**: TBD  
**Fecha inicio**: TBD  
**Fecha fin estimada**: TBD  

## 📂 **Archivos a crear/modificar**

- `app/src/main/java/com/lacs/addblocktest/dns/DnsPacketParser.kt`
- `app/src/main/java/com/lacs/addblocktest/dns/DnsQuery.kt`
- `app/src/main/java/com/lacs/addblocktest/dns/DnsResponse.kt`
- `app/src/main/java/com/lacs/addblocktest/utils/NetworkPacketUtils.kt`
- `app/src/test/java/com/lacs/addblocktest/dns/DnsPacketParserTest.kt`

---

**Actualizado**: 5 de septiembre de 2025
