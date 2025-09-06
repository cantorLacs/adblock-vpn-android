package com.lacs.addblocktest.dns

import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Parser para paquetes DNS
 * Extrae información de DNS queries y genera respuestas bloqueadas
 */
class DnsPacketParser {
    
    companion object {
        private const val TAG = "DnsPacketParser"
        
        // Puertos DNS
        const val DNS_PORT = 53
        
        // Protocolos IP
        const val IP_PROTOCOL_UDP = 17
        const val IP_PROTOCOL_TCP = 6
        
        // Offsets en el paquete IP
        const val IP_PROTOCOL_OFFSET = 9
        const val IP_HEADER_LENGTH_OFFSET = 0
        const val IP_TOTAL_LENGTH_OFFSET = 2
        const val IP_DEST_ADDRESS_OFFSET = 16
        const val IP_SOURCE_ADDRESS_OFFSET = 12
        
        // Offsets en el header UDP
        const val UDP_SOURCE_PORT_OFFSET = 0
        const val UDP_DEST_PORT_OFFSET = 2
        const val UDP_LENGTH_OFFSET = 4
        const val UDP_HEADER_SIZE = 8
        
        // DNS Header offsets
        const val DNS_ID_OFFSET = 0
        const val DNS_FLAGS_OFFSET = 2
        const val DNS_QUESTIONS_OFFSET = 4
        const val DNS_ANSWERS_OFFSET = 6
        const val DNS_HEADER_SIZE = 12
        
        // DNS Flags
        const val DNS_FLAG_RESPONSE = 0x8000
        const val DNS_FLAG_QUERY = 0x0000
        const val DNS_RCODE_NXDOMAIN = 0x0003
    }
    
    /**
     * Verifica si un paquete es una DNS query
     */
    fun isDnsQuery(packet: ByteArray): Boolean {
        return try {
            if (packet.size < 28) return false // IP(20) + UDP(8) minimum
            
            val buffer = ByteBuffer.wrap(packet)
            buffer.order(ByteOrder.BIG_ENDIAN)
            
            // Verificar que es UDP
            val protocol = packet[IP_PROTOCOL_OFFSET].toInt() and 0xFF
            if (protocol != IP_PROTOCOL_UDP) return false
            
            // Obtener longitud del header IP
            val ipHeaderLength = (packet[IP_HEADER_LENGTH_OFFSET].toInt() and 0x0F) * 4
            if (packet.size < ipHeaderLength + UDP_HEADER_SIZE) return false
            
            // Verificar puerto destino DNS
            val udpOffset = ipHeaderLength
            val destPort = buffer.getShort(udpOffset + UDP_DEST_PORT_OFFSET).toInt() and 0xFFFF
            
            if (destPort != DNS_PORT) return false
            
            // Verificar que hay suficiente espacio para DNS header
            val dnsOffset = udpOffset + UDP_HEADER_SIZE
            if (packet.size < dnsOffset + DNS_HEADER_SIZE) return false
            
            // Verificar que es una query (no response)
            val dnsFlags = buffer.getShort(dnsOffset + DNS_FLAGS_OFFSET).toInt() and 0xFFFF
            val isResponse = (dnsFlags and DNS_FLAG_RESPONSE) != 0
            
            !isResponse // Solo procesar queries, no responses
            
        } catch (e: Exception) {
            Log.w(TAG, "Error checking if packet is DNS query", e)
            false
        }
    }
    
    /**
     * Parsea una DNS query y extrae la información
     */
    fun parseDnsQuery(packet: ByteArray): DnsQuery? {
        return try {
            if (!isDnsQuery(packet)) return null
            
            val buffer = ByteBuffer.wrap(packet)
            buffer.order(ByteOrder.BIG_ENDIAN)
            
            // Calcular offsets
            val ipHeaderLength = (packet[IP_HEADER_LENGTH_OFFSET].toInt() and 0x0F) * 4
            val udpOffset = ipHeaderLength
            val dnsOffset = udpOffset + UDP_HEADER_SIZE
            
            // Extraer DNS header
            val transactionId = buffer.getShort(dnsOffset + DNS_ID_OFFSET).toInt() and 0xFFFF
            val flags = buffer.getShort(dnsOffset + DNS_FLAGS_OFFSET).toInt() and 0xFFFF
            val questions = buffer.getShort(dnsOffset + DNS_QUESTIONS_OFFSET).toInt() and 0xFFFF
            
            if (questions == 0) return null
            
            // Extraer domain name (solo la primera question)
            val questionOffset = dnsOffset + DNS_HEADER_SIZE
            val domain = extractDomainName(packet, questionOffset) ?: return null
            
            // Extraer query type y class
            val nameLength = calculateDomainNameLength(packet, questionOffset)
            val typeOffset = questionOffset + nameLength
            
            if (packet.size < typeOffset + 4) return null
            
            val queryType = buffer.getShort(typeOffset).toInt() and 0xFFFF
            val queryClass = buffer.getShort(typeOffset + 2).toInt() and 0xFFFF
            
            // Extraer IPs de origen y destino
            val sourceIp = extractIpAddress(packet, IP_SOURCE_ADDRESS_OFFSET)
            val destIp = extractIpAddress(packet, IP_DEST_ADDRESS_OFFSET)
            
            Log.d(TAG, "Parsed DNS query: $domain (type=$queryType, class=$queryClass)")
            
            DnsQuery(
                transactionId = transactionId,
                flags = flags,
                domain = domain,
                queryType = queryType,
                queryClass = queryClass,
                sourceIp = sourceIp,
                destIp = destIp,
                originalPacket = packet
            )
            
        } catch (e: Exception) {
            Log.w(TAG, "Error parsing DNS query", e)
            null
        }
    }
    
    /**
     * Extrae el domain name de una DNS query
     */
    private fun extractDomainName(packet: ByteArray, offset: Int): String? {
        return try {
            val domain = StringBuilder()
            var currentOffset = offset
            
            while (currentOffset < packet.size) {
                val length = packet[currentOffset].toInt() and 0xFF
                
                if (length == 0) break // End of domain name
                
                if (length > 63) {
                    // Compression pointer - por ahora no lo soportamos
                    Log.w(TAG, "DNS compression not supported yet")
                    return null
                }
                
                if (currentOffset + length + 1 > packet.size) {
                    Log.w(TAG, "Invalid domain name length")
                    return null
                }
                
                if (domain.isNotEmpty()) domain.append('.')
                
                currentOffset++
                val label = String(packet, currentOffset, length, Charsets.UTF_8)
                domain.append(label)
                currentOffset += length
            }
            
            if (domain.isEmpty()) null else domain.toString().lowercase()
            
        } catch (e: Exception) {
            Log.w(TAG, "Error extracting domain name", e)
            null
        }
    }
    
    /**
     * Calcula la longitud total del domain name (incluyendo length bytes y null terminator)
     */
    private fun calculateDomainNameLength(packet: ByteArray, offset: Int): Int {
        var currentOffset = offset
        var totalLength = 0
        
        while (currentOffset < packet.size) {
            val length = packet[currentOffset].toInt() and 0xFF
            totalLength++
            
            if (length == 0) break
            if (length > 63) break // Compression pointer
            
            currentOffset += length + 1
            totalLength += length
        }
        
        return totalLength
    }
    
    /**
     * Extrae una dirección IP del paquete
     */
    private fun extractIpAddress(packet: ByteArray, offset: Int): String {
        return try {
            "${packet[offset].toInt() and 0xFF}.${packet[offset + 1].toInt() and 0xFF}.${packet[offset + 2].toInt() and 0xFF}.${packet[offset + 3].toInt() and 0xFF}"
        } catch (e: Exception) {
            "0.0.0.0"
        }
    }
    
    /**
     * Genera una respuesta DNS bloqueada (NXDOMAIN)
     */
    fun generateBlockedResponse(query: DnsQuery): ByteArray? {
        return try {
            generateDnsResponse(query, DnsResponseType.NXDOMAIN, "0.0.0.0")
        } catch (e: Exception) {
            Log.e(TAG, "Error generating blocked response", e)
            null
        }
    }
    
    /**
     * Genera una respuesta DNS que redirige a localhost
     */
    fun generateLocalhostResponse(query: DnsQuery): ByteArray? {
        return try {
            generateDnsResponse(query, DnsResponseType.LOCALHOST, "127.0.0.1")
        } catch (e: Exception) {
            Log.e(TAG, "Error generating localhost response", e)
            null
        }
    }
    
    /**
     * Genera una respuesta DNS genérica
     */
    private fun generateDnsResponse(query: DnsQuery, responseType: DnsResponseType, targetIp: String): ByteArray {
        val originalPacket = query.originalPacket
        val response = originalPacket.copyOf()
        
        // Calcular offsets
        val ipHeaderLength = (originalPacket[IP_HEADER_LENGTH_OFFSET].toInt() and 0x0F) * 4
        val udpOffset = ipHeaderLength
        val dnsOffset = udpOffset + UDP_HEADER_SIZE
        
        val buffer = ByteBuffer.wrap(response)
        buffer.order(ByteOrder.BIG_ENDIAN)
        
        // Intercambiar IPs (source <-> dest)
        val sourceIp = originalPacket.copyOfRange(IP_SOURCE_ADDRESS_OFFSET, IP_SOURCE_ADDRESS_OFFSET + 4)
        val destIp = originalPacket.copyOfRange(IP_DEST_ADDRESS_OFFSET, IP_DEST_ADDRESS_OFFSET + 4)
        
        System.arraycopy(destIp, 0, response, IP_SOURCE_ADDRESS_OFFSET, 4)
        System.arraycopy(sourceIp, 0, response, IP_DEST_ADDRESS_OFFSET, 4)
        
        // Intercambiar puertos UDP
        val sourcePort = buffer.getShort(udpOffset + UDP_SOURCE_PORT_OFFSET)
        val destPort = buffer.getShort(udpOffset + UDP_DEST_PORT_OFFSET)
        
        buffer.putShort(udpOffset + UDP_SOURCE_PORT_OFFSET, destPort)
        buffer.putShort(udpOffset + UDP_DEST_PORT_OFFSET, sourcePort)
        
        // Modificar DNS header para respuesta
        var flags = DNS_FLAG_RESPONSE // Set response bit
        
        when (responseType) {
            DnsResponseType.NXDOMAIN -> {
                flags = flags or DNS_RCODE_NXDOMAIN
                buffer.putShort(dnsOffset + DNS_FLAGS_OFFSET, flags.toShort())
                buffer.putShort(dnsOffset + DNS_ANSWERS_OFFSET, 0) // No answers
            }
            
            DnsResponseType.LOCALHOST -> {
                buffer.putShort(dnsOffset + DNS_FLAGS_OFFSET, flags.toShort())
                buffer.putShort(dnsOffset + DNS_ANSWERS_OFFSET, 1) // One answer
                
                // TODO: Agregar answer section con IP de localhost
                // Por ahora, simplemente usar NXDOMAIN
                flags = flags or DNS_RCODE_NXDOMAIN
                buffer.putShort(dnsOffset + DNS_FLAGS_OFFSET, flags.toShort())
                buffer.putShort(dnsOffset + DNS_ANSWERS_OFFSET, 0)
            }
        }
        
        return response
    }
}

/**
 * Tipos de respuesta DNS
 */
enum class DnsResponseType {
    NXDOMAIN,   // Domain doesn't exist
    LOCALHOST   // Redirect to localhost
}
