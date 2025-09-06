package com.lacs.addblocktest.filter

import android.content.Context
import android.util.Log
import com.lacs.addblocktest.blacklist.AdCategory
import com.lacs.addblocktest.blacklist.DomainBlacklistManager
import com.lacs.addblocktest.dns.DnsPacketParser
import com.lacs.addblocktest.dns.DnsQuery
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Motor de filtrado DNS que integra parsing y blacklist
 * Se integra con AdBlockVpnService para filtrar anuncios en tiempo real
 */
class DnsFilterEngine(private val context: Context) {
    
    companion object {
        private const val TAG = "DnsFilterEngine"
    }
    
    private val dnsParser = DnsPacketParser()
    private val blacklistManager = DomainBlacklistManager(context)
    
    // Cache de decisiones de filtrado para performance
    private val decisionCache = ConcurrentHashMap<String, FilterDecision>()
    private val maxCacheSize = 1000
    
    // Estadísticas
    private val statistics = FilterStatistics()
    
    /**
     * Procesa un paquete de red y decide si bloquearlo
     */
    fun processPacket(packet: ByteArray): FilterResult {
        return try {
            // 1. Verificar si es una DNS query
            if (!dnsParser.isDnsQuery(packet)) {
                return FilterResult(
                    action = FilterAction.ALLOW,
                    originalPacket = packet,
                    responsePacket = null,
                    domain = null,
                    category = null,
                    reason = "Not a DNS query"
                )
            }
            
            // 2. Parsear la DNS query
            val dnsQuery = dnsParser.parseDnsQuery(packet)
                ?: return FilterResult(
                    action = FilterAction.ALLOW,
                    originalPacket = packet,
                    responsePacket = null,
                    domain = null,
                    category = null,
                    reason = "Failed to parse DNS query"
                )
            
            statistics.recordQuery(dnsQuery.domain)
            
            // 3. Tomar decisión de filtrado
            val decision = makeFilterDecision(dnsQuery.domain)
            
            // 4. Generar respuesta si es necesario
            val responsePacket = when (decision.action) {
                FilterAction.BLOCK -> {
                    statistics.recordBlocked(dnsQuery.domain, decision.category)
                    dnsParser.generateBlockedResponse(dnsQuery)
                }
                FilterAction.REDIRECT -> {
                    statistics.recordBlocked(dnsQuery.domain, decision.category)
                    dnsParser.generateLocalhostResponse(dnsQuery)
                }
                FilterAction.ALLOW -> null
                FilterAction.ERROR -> null
            }
            
            FilterResult(
                action = decision.action,
                originalPacket = packet,
                responsePacket = responsePacket,
                domain = dnsQuery.domain,
                category = decision.category,
                reason = decision.reason
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "Error processing packet", e)
            statistics.recordError()
            
            FilterResult(
                action = FilterAction.ERROR,
                originalPacket = packet,
                responsePacket = null,
                domain = null,
                category = null,
                reason = "Processing error: ${e.message}"
            )
        }
    }
    
    /**
     * Toma decisión de filtrado para un dominio
     */
    private fun makeFilterDecision(domain: String): FilterDecision {
        // Verificar cache primero
        decisionCache[domain]?.let { cached ->
            return cached
        }
        
        val decision = if (blacklistManager.isBlocked(domain)) {
            val category = blacklistManager.getCategory(domain)
            
            FilterDecision(
                action = FilterAction.BLOCK,
                reason = "Domain blocked - category: $category",
                category = category
            )
        } else {
            FilterDecision(
                action = FilterAction.ALLOW,
                reason = "Domain not in blacklist",
                category = null
            )
        }
        
        // Cachear decisión (con límite de cache)
        if (decisionCache.size < maxCacheSize) {
            decisionCache[domain] = decision
        }
        
        return decision
    }
    
    /**
     * Obtiene estadísticas del filtrado
     */
    fun getStatistics(): FilterStatistics {
        return statistics.copy()
    }
    
    /**
     * Obtiene estadísticas de la blacklist
     */
    fun getBlacklistStatistics() = blacklistManager.getStatistics()
    
    /**
     * Agrega un dominio personalizado a la blacklist
     */
    fun addCustomDomain(domain: String) {
        blacklistManager.addDomain(domain, AdCategory.CUSTOM)
        decisionCache.remove(domain) // Invalidar cache
        Log.i(TAG, "Added custom blocked domain: $domain")
    }
    
    /**
     * Remueve un dominio de la blacklist
     */
    fun removeDomain(domain: String) {
        blacklistManager.removeDomain(domain)
        decisionCache.remove(domain) // Invalidar cache
        Log.i(TAG, "Removed domain from blacklist: $domain")
    }
    
    /**
     * Limpia el cache de decisiones
     */
    fun clearCache() {
        decisionCache.clear()
        Log.d(TAG, "Decision cache cleared")
    }
    
    /**
     * Obtiene información de debugging
     */
    fun getDebugInfo(): FilterDebugInfo {
        return FilterDebugInfo(
            cacheSize = decisionCache.size,
            blacklistStats = blacklistManager.getStatistics(),
            filterStats = statistics,
            recentQueries = statistics.getRecentQueries(10)
        )
    }
}

/**
 * Resultado del procesamiento de un paquete
 */
data class FilterResult(
    val action: FilterAction,
    val originalPacket: ByteArray,
    val responsePacket: ByteArray?,
    val domain: String?,
    val category: AdCategory?,
    val reason: String
)

/**
 * Decisión de filtrado para un dominio
 */
data class FilterDecision(
    val action: FilterAction,
    val reason: String,
    val category: AdCategory?,
    val targetIp: String? = null
)

/**
 * Acciones de filtrado posibles
 */
enum class FilterAction {
    ALLOW,      // Permitir el tráfico
    BLOCK,      // Bloquear con NXDOMAIN
    REDIRECT,   // Redirigir a localhost
    ERROR       // Error en el procesamiento
}

/**
 * Estadísticas del filtrado
 */
class FilterStatistics {
    private val totalQueries = AtomicLong(0)
    private val blockedQueries = AtomicLong(0)
    private val errors = AtomicLong(0)
    private val blockedByCategory = ConcurrentHashMap<AdCategory, AtomicLong>()
    private val topBlockedDomains = ConcurrentHashMap<String, AtomicLong>()
    private val recentQueries = mutableListOf<QueryRecord>()
    private val maxRecentQueries = 100
    
    fun recordQuery(domain: String) {
        totalQueries.incrementAndGet()
        
        synchronized(recentQueries) {
            recentQueries.add(QueryRecord(domain, System.currentTimeMillis(), false))
            if (recentQueries.size > maxRecentQueries) {
                recentQueries.removeAt(0)
            }
        }
    }
    
    fun recordBlocked(domain: String, category: AdCategory?) {
        blockedQueries.incrementAndGet()
        
        category?.let {
            blockedByCategory.computeIfAbsent(it) { AtomicLong(0) }.incrementAndGet()
        }
        
        topBlockedDomains.computeIfAbsent(domain) { AtomicLong(0) }.incrementAndGet()
        
        synchronized(recentQueries) {
            // Actualizar el último query como bloqueado
            if (recentQueries.isNotEmpty()) {
                val last = recentQueries.last()
                if (last.domain == domain) {
                    recentQueries[recentQueries.size - 1] = last.copy(blocked = true)
                }
            }
        }
    }
    
    fun recordError() {
        errors.incrementAndGet()
    }
    
    fun getTotalQueries(): Long = totalQueries.get()
    fun getBlockedQueries(): Long = blockedQueries.get()
    fun getErrors(): Long = errors.get()
    
    // Propiedades públicas para compatibilidad
    val dnsQueries: Long get() = getTotalQueries()
    val categoryStatistics: Map<AdCategory, Long> get() = getCategoryStats()
    
    fun getBlockRate(): Double {
        val total = getTotalQueries()
        return if (total > 0) getBlockedQueries().toDouble() / total else 0.0
    }
    
    fun getTopBlockedDomains(limit: Int = 10): List<Pair<String, Long>> {
        return topBlockedDomains.map { it.key to it.value.get() }
            .sortedByDescending { it.second }
            .take(limit)
    }
    
    fun getCategoryStats(): Map<AdCategory, Long> {
        return blockedByCategory.mapValues { it.value.get() }
    }
    
    fun getRecentQueries(limit: Int): List<QueryRecord> {
        synchronized(recentQueries) {
            return recentQueries.takeLast(limit)
        }
    }
    
    fun copy(): FilterStatistics {
        val copy = FilterStatistics()
        copy.totalQueries.set(this.totalQueries.get())
        copy.blockedQueries.set(this.blockedQueries.get())
        copy.errors.set(this.errors.get())
        
        for ((category, count) in this.blockedByCategory) {
            copy.blockedByCategory[category] = AtomicLong(count.get())
        }
        
        for ((domain, count) in this.topBlockedDomains) {
            copy.topBlockedDomains[domain] = AtomicLong(count.get())
        }
        
        return copy
    }
}

/**
 * Registro de una query DNS
 */
data class QueryRecord(
    val domain: String,
    val timestamp: Long,
    val blocked: Boolean
)

/**
 * Información de debugging
 */
data class FilterDebugInfo(
    val cacheSize: Int,
    val blacklistStats: com.lacs.addblocktest.blacklist.BlacklistStatistics,
    val filterStats: FilterStatistics,
    val recentQueries: List<QueryRecord>
)
