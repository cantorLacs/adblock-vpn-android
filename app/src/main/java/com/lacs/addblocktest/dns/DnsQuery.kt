package com.lacs.addblocktest.dns

/**
 * Representa una consulta DNS parseada
 */
data class DnsQuery(
    val transactionId: Int,
    val flags: Int,
    val domain: String,
    val queryType: Int,
    val queryClass: Int,
    val sourceIp: String,
    val destIp: String,
    val originalPacket: ByteArray,
    val timestamp: Long = System.currentTimeMillis()
) {
    
    /**
     * Tipos de query DNS comunes
     */
    object QueryType {
        const val A = 1      // IPv4 address
        const val AAAA = 28  // IPv6 address
        const val CNAME = 5  // Canonical name
        const val MX = 15    // Mail exchange
        const val TXT = 16   // Text record
        const val NS = 2     // Name server
    }
    
    /**
     * Clases de query DNS
     */
    object QueryClass {
        const val IN = 1     // Internet
    }
    
    /**
     * Obtiene el tipo de query como string
     */
    fun getQueryTypeString(): String {
        return when (queryType) {
            QueryType.A -> "A"
            QueryType.AAAA -> "AAAA"
            QueryType.CNAME -> "CNAME"
            QueryType.MX -> "MX"
            QueryType.TXT -> "TXT"
            QueryType.NS -> "NS"
            else -> "TYPE$queryType"
        }
    }
    
    /**
     * Verifica si es una query para dirección IPv4
     */
    fun isAddressQuery(): Boolean {
        return queryType == QueryType.A || queryType == QueryType.AAAA
    }
    
    /**
     * Obtiene el dominio root (ej: "example.com" de "subdomain.example.com")
     */
    fun getRootDomain(): String {
        val parts = domain.split(".")
        return if (parts.size >= 2) {
            "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
        } else {
            domain
        }
    }
    
    /**
     * Verifica si el dominio coincide con un patrón wildcard
     */
    fun matchesWildcard(pattern: String): Boolean {
        if (!pattern.startsWith("*.")) {
            return domain.equals(pattern, ignoreCase = true)
        }
        
        val suffix = pattern.substring(2) // Remove "*."
        return domain.equals(suffix, ignoreCase = true) || 
               domain.endsWith(".$suffix", ignoreCase = true)
    }
    
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        
        other as DnsQuery
        
        if (transactionId != other.transactionId) return false
        if (domain != other.domain) return false
        if (queryType != other.queryType) return false
        if (sourceIp != other.sourceIp) return false
        
        return true
    }
    
    override fun hashCode(): Int {
        var result = transactionId
        result = 31 * result + domain.hashCode()
        result = 31 * result + queryType
        result = 31 * result + sourceIp.hashCode()
        return result
    }
    
    override fun toString(): String {
        return "DnsQuery(domain='$domain', type=${getQueryTypeString()}, id=$transactionId, source=$sourceIp)"
    }
}
