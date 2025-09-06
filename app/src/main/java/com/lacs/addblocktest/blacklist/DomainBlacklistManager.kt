package com.lacs.addblocktest.blacklist

import android.content.Context
import android.util.Log
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.collections.HashSet

/**
 * Gestiona las listas de dominios bloqueados para anuncios
 */
class DomainBlacklistManager(private val context: Context) {
    
    companion object {
        private const val TAG = "DomainBlacklistManager"
    }
    
    // Dominios exactos bloqueados
    private val exactDomains = ConcurrentHashMap<String, AdCategory>()
    
    // Patrones wildcard (*.example.com)
    private val wildcardPatterns = mutableListOf<WildcardPattern>()
    
    // Bloom filter para verificación rápida
    private var bloomFilter: SimpleBloomFilter? = null
    
    // Estadísticas
    private var totalDomainsLoaded = 0
    private var lastUpdateTime = 0L
    
    init {
        loadDefaultBlacklists()
    }
    
    /**
     * Verifica si un dominio está bloqueado
     */
    fun isBlocked(domain: String): Boolean {
        val cleanDomain = domain.lowercase().trim()
        
        // 1. Verificación rápida con Bloom filter
        bloomFilter?.let { filter ->
            if (!filter.mightContain(cleanDomain)) {
                return false // Definitivamente no está bloqueado
            }
        }
        
        // 2. Verificar dominios exactos
        if (exactDomains.containsKey(cleanDomain)) {
            return true
        }
        
        // 3. Verificar patrones wildcard
        synchronized(wildcardPatterns) {
            for (pattern in wildcardPatterns) {
                if (matchesWildcard(cleanDomain, pattern.pattern)) {
                    return true
                }
            }
        }
        
        return false
    }
    
    /**
     * Obtiene la categoría de un dominio bloqueado
     */
    fun getCategory(domain: String): AdCategory? {
        val cleanDomain = domain.lowercase().trim()
        
        // Buscar en dominios exactos
        exactDomains[cleanDomain]?.let { return it }
        
        // Buscar en wildcards
        synchronized(wildcardPatterns) {
            for (pattern in wildcardPatterns) {
                if (matchesWildcard(cleanDomain, pattern.pattern)) {
                    return pattern.category
                }
            }
        }
        
        return null
    }
    
    /**
     * Agrega un dominio a la blacklist
     */
    fun addDomain(domain: String, category: AdCategory) {
        val cleanDomain = domain.lowercase().trim()
        
        if (cleanDomain.startsWith("*.")) {
            // Patrón wildcard
            synchronized(wildcardPatterns) {
                wildcardPatterns.add(WildcardPattern(cleanDomain, category))
            }
        } else {
            // Dominio exacto
            exactDomains[cleanDomain] = category
        }
        
        // Agregar al bloom filter
        bloomFilter?.add(cleanDomain)
        
        Log.d(TAG, "Added domain to blacklist: $cleanDomain ($category)")
    }
    
    /**
     * Remueve un dominio de la blacklist
     */
    fun removeDomain(domain: String) {
        val cleanDomain = domain.lowercase().trim()
        
        exactDomains.remove(cleanDomain)
        
        synchronized(wildcardPatterns) {
            wildcardPatterns.removeAll { it.pattern == cleanDomain }
        }
        
        Log.d(TAG, "Removed domain from blacklist: $cleanDomain")
    }
    
    /**
     * Carga las blacklists por defecto
     */
    private fun loadDefaultBlacklists() {
        Log.i(TAG, "Loading default blacklists...")
        
        try {
            // Crear bloom filter
            bloomFilter = SimpleBloomFilter(10000, 0.01)
            
            // Cargar gaming ads
            loadGamingAds()
            
            // Cargar video ads comunes
            loadVideoAds()
            
            // Cargar analytics/tracking
            loadAnalyticsTracking()
            
            totalDomainsLoaded = exactDomains.size + wildcardPatterns.size
            lastUpdateTime = System.currentTimeMillis()
            
            Log.i(TAG, "Loaded $totalDomainsLoaded domains in blacklist")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error loading default blacklists", e)
        }
    }
    
    /**
     * Carga dominios de anuncios en gaming
     */
    private fun loadGamingAds() {
        val gamingDomains = listOf(
            // Unity Ads
            "ads.unity3d.com",
            "unityads.unity3d.com",
            "config.unityads.unity3d.com",
            "ads-api.unity3d.com",
            
            // Google AdMob
            "googleads.g.doubleclick.net",
            "pagead2.googlesyndication.com",
            "tpc.googlesyndication.com",
            "video-ad-stats.googlesyndication.com",
            "media.admob.com",
            "*.googlesyndication.com",
            
            // Vungle
            "ads.api.vungle.com",
            "config.vungle.com",
            "cdn-lb.vungle.com",
            "*.vungle.com",
            
            // IronSource
            "init-mobile.ironsrc.com",
            "mobileads.ironsrc.com",
            "rv-gateway.ironsrc.com",
            "*.ironsrc.com",
            
            // AppLovin
            "pdn.applovin.com",
            "ms.applovin.com",
            "*.applovin.com",
            
            // Chartboost
            "live.chartboost.com",
            "analytics.chartboost.com",
            "*.chartboost.com",
            
            // Facebook Audience Network
            "an.facebook.com",
            "graph.facebook.com",
            "*.facebook.com/tr"
        )
        
        for (domain in gamingDomains) {
            addDomain(domain, AdCategory.GAMING_ADS)
        }
    }
    
    /**
     * Carga dominios de video ads
     */
    private fun loadVideoAds() {
        val videoDomains = listOf(
            "doubleclick.net",
            "*.doubleclick.net",
            "googleadservices.com",
            "googlesyndication.com",
            "*.amazon-adsystem.com",
            "adsystem.windows.com",
            "*.adsystem.windows.com"
        )
        
        for (domain in videoDomains) {
            addDomain(domain, AdCategory.VIDEO_ADS)
        }
    }
    
    /**
     * Carga dominios de analytics y tracking
     */
    private fun loadAnalyticsTracking() {
        val analyticsDomains = listOf(
            "google-analytics.com",
            "*.google-analytics.com",
            "googletagmanager.com",
            "*.googletagmanager.com",
            "facebook.com/tr",
            "*.facebook.com/tr"
        )
        
        for (domain in analyticsDomains) {
            addDomain(domain, AdCategory.ANALYTICS)
        }
    }
    
    /**
     * Verifica si un dominio coincide con un patrón wildcard
     */
    private fun matchesWildcard(domain: String, pattern: String): Boolean {
        if (!pattern.startsWith("*.")) {
            return domain == pattern
        }
        
        val suffix = pattern.substring(2) // Remove "*."
        return domain == suffix || domain.endsWith(".$suffix")
    }
    
    /**
     * Obtiene estadísticas de la blacklist
     */
    fun getStatistics(): BlacklistStatistics {
        return BlacklistStatistics(
            totalDomains = totalDomainsLoaded,
            exactDomains = exactDomains.size,
            wildcardPatterns = wildcardPatterns.size,
            lastUpdateTime = lastUpdateTime,
            categoryCounts = getCategoryCounts()
        )
    }
    
    /**
     * Obtiene conteos por categoría
     */
    private fun getCategoryCounts(): Map<AdCategory, Int> {
        val counts = mutableMapOf<AdCategory, Int>()
        
        // Contar dominios exactos
        for (category in exactDomains.values) {
            counts[category] = (counts[category] ?: 0) + 1
        }
        
        // Contar wildcards
        synchronized(wildcardPatterns) {
            for (pattern in wildcardPatterns) {
                counts[pattern.category] = (counts[pattern.category] ?: 0) + 1
            }
        }
        
        return counts
    }
    
    /**
     * Limpia todas las listas
     */
    fun clear() {
        exactDomains.clear()
        synchronized(wildcardPatterns) {
            wildcardPatterns.clear()
        }
        bloomFilter = null
        totalDomainsLoaded = 0
        Log.i(TAG, "Blacklist cleared")
    }
}

/**
 * Categorías de anuncios
 */
enum class AdCategory {
    GAMING_ADS,
    VIDEO_ADS,
    BANNER_ADS,
    ANALYTICS,
    TRACKING,
    CUSTOM
}

/**
 * Patrón wildcard con categoría
 */
data class WildcardPattern(
    val pattern: String,
    val category: AdCategory
)

/**
 * Estadísticas de la blacklist
 */
data class BlacklistStatistics(
    val totalDomains: Int,
    val exactDomains: Int,
    val wildcardPatterns: Int,
    val lastUpdateTime: Long,
    val categoryCounts: Map<AdCategory, Int>
)
