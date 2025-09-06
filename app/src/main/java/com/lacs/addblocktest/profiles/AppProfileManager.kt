package com.lacs.addblocktest.profiles

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.lacs.addblocktest.blacklist.AdCategory
import com.lacs.addblocktest.detector.AppCategory
import com.lacs.addblocktest.detector.AppInfo
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Gestor de perfiles de aplicaciones para filtrado personalizado
 * Permite configurar niveles de filtrado específicos por app
 */
class AppProfileManager(private val context: Context) {
    
    companion object {
        private const val TAG = "AppProfileManager"
        private const val PREFS_NAME = "app_profiles"
        private const val KEY_PROFILES = "profiles"
        private const val KEY_DEFAULT_GAMING_PROFILE = "default_gaming"
        private const val KEY_DEFAULT_GENERAL_PROFILE = "default_general"
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val profileCache = ConcurrentHashMap<String, AppProfile>()
    private var defaultGamingProfile: AppProfile
    private var defaultGeneralProfile: AppProfile
    
    init {
        // Cargar perfiles por defecto
        defaultGamingProfile = createDefaultGamingProfile()
        defaultGeneralProfile = createDefaultGeneralProfile()
        
        // Cargar perfiles guardados
        loadProfilesFromStorage()
    }
    
    /**
     * Obtiene el perfil para una aplicación específica
     */
    fun getProfileForApp(appInfo: AppInfo): AppProfile {
        // Buscar perfil personalizado primero
        profileCache[appInfo.packageName]?.let { return it }
        
        // Usar perfil por defecto según categoría
        return when {
            appInfo.isGamingApp -> defaultGamingProfile
            appInfo.category == AppCategory.SOCIAL -> createSocialMediaProfile()
            appInfo.category == AppCategory.BROWSER -> createBrowserProfile()
            appInfo.category == AppCategory.MEDIA -> createMediaProfile()
            else -> defaultGeneralProfile
        }
    }
    
    /**
     * Crea un perfil personalizado para una app
     */
    fun createCustomProfile(
        packageName: String,
        appName: String,
        filteringLevel: FilteringLevel,
        enabledCategories: Set<AdCategory>,
        customDomains: List<String> = emptyList(),
        whitelistedDomains: List<String> = emptyList()
    ): AppProfile {
        val profile = AppProfile(
            packageName = packageName,
            appName = appName,
            filteringLevel = filteringLevel,
            enabledCategories = enabledCategories,
            customBlockedDomains = customDomains,
            whitelistedDomains = whitelistedDomains,
            isCustom = true,
            lastModified = System.currentTimeMillis()
        )
        
        profileCache[packageName] = profile
        saveProfilesToStorage()
        
        Log.d(TAG, "Created custom profile for $appName with filtering level: $filteringLevel")
        return profile
    }
    
    /**
     * Actualiza un perfil existente
     */
    fun updateProfile(packageName: String, updatedProfile: AppProfile) {
        profileCache[packageName] = updatedProfile.copy(lastModified = System.currentTimeMillis())
        saveProfilesToStorage()
    }
    
    /**
     * Elimina un perfil personalizado
     */
    fun removeProfile(packageName: String) {
        profileCache.remove(packageName)
        saveProfilesToStorage()
    }
    
    /**
     * Obtiene todos los perfiles personalizados
     */
    fun getAllCustomProfiles(): List<AppProfile> {
        return profileCache.values.filter { it.isCustom }.sortedBy { it.appName }
    }
    
    /**
     * Crea perfil por defecto para gaming apps
     */
    private fun createDefaultGamingProfile(): AppProfile {
        return AppProfile(
            packageName = "default.gaming",
            appName = "Gaming Apps (Default)",
            filteringLevel = FilteringLevel.AGGRESSIVE,
            enabledCategories = setOf(
                AdCategory.GAMING_ADS,
                AdCategory.VIDEO_ADS,
                AdCategory.BANNER_ADS,
                AdCategory.ANALYTICS,
                AdCategory.TRACKING
            ),
            customBlockedDomains = listOf(
                "*.unityads.unity3d.com",
                "*.ads.unity3d.com",
                "*.googlesyndication.com",
                "*.doubleclick.net"
            ),
            whitelistedDomains = emptyList(),
            isCustom = false,
            lastModified = System.currentTimeMillis()
        )
    }
    
    /**
     * Crea perfil por defecto general
     */
    private fun createDefaultGeneralProfile(): AppProfile {
        return AppProfile(
            packageName = "default.general",
            appName = "General Apps (Default)",
            filteringLevel = FilteringLevel.BALANCED,
            enabledCategories = setOf(
                AdCategory.BANNER_ADS,
                AdCategory.ANALYTICS,
                AdCategory.TRACKING
            ),
            customBlockedDomains = emptyList(),
            whitelistedDomains = emptyList(),
            isCustom = false,
            lastModified = System.currentTimeMillis()
        )
    }
    
    /**
     * Crea perfil para redes sociales
     */
    private fun createSocialMediaProfile(): AppProfile {
        return AppProfile(
            packageName = "default.social",
            appName = "Social Media (Default)",
            filteringLevel = FilteringLevel.CONSERVATIVE,
            enabledCategories = setOf(
                AdCategory.TRACKING,
                AdCategory.ANALYTICS
            ),
            customBlockedDomains = listOf(
                "*.facebook.com/tr",
                "*.google-analytics.com"
            ),
            whitelistedDomains = emptyList(),
            isCustom = false,
            lastModified = System.currentTimeMillis()
        )
    }
    
    /**
     * Crea perfil para navegadores
     */
    private fun createBrowserProfile(): AppProfile {
        return AppProfile(
            packageName = "default.browser",
            appName = "Browser (Default)",
            filteringLevel = FilteringLevel.AGGRESSIVE,
            enabledCategories = setOf(
                AdCategory.BANNER_ADS,
                AdCategory.VIDEO_ADS,
                AdCategory.TRACKING,
                AdCategory.ANALYTICS
            ),
            customBlockedDomains = listOf(
                "*.googlesyndication.com",
                "*.doubleclick.net",
                "*.googletagmanager.com"
            ),
            whitelistedDomains = emptyList(),
            isCustom = false,
            lastModified = System.currentTimeMillis()
        )
    }
    
    /**
     * Crea perfil para apps multimedia
     */
    private fun createMediaProfile(): AppProfile {
        return AppProfile(
            packageName = "default.media",
            appName = "Media Apps (Default)",
            filteringLevel = FilteringLevel.BALANCED,
            enabledCategories = setOf(
                AdCategory.BANNER_ADS,
                AdCategory.VIDEO_ADS,
                AdCategory.TRACKING
            ),
            customBlockedDomains = emptyList(),
            whitelistedDomains = listOf(
                "*.youtube.com",
                "*.spotify.com",
                "*.netflix.com" // No bloquear CDNs de contenido
            ),
            isCustom = false,
            lastModified = System.currentTimeMillis()
        )
    }
    
    /**
     * Guarda los perfiles en SharedPreferences
     */
    private fun saveProfilesToStorage() {
        try {
            val jsonArray = JSONArray()
            profileCache.values.filter { it.isCustom }.forEach { profile ->
                jsonArray.put(profile.toJson())
            }
            
            prefs.edit()
                .putString(KEY_PROFILES, jsonArray.toString())
                .putString(KEY_DEFAULT_GAMING_PROFILE, defaultGamingProfile.toJson().toString())
                .putString(KEY_DEFAULT_GENERAL_PROFILE, defaultGeneralProfile.toJson().toString())
                .apply()
                
        } catch (e: Exception) {
            Log.e(TAG, "Error saving profiles to storage", e)
        }
    }
    
    /**
     * Carga los perfiles desde SharedPreferences
     */
    private fun loadProfilesFromStorage() {
        try {
            // Cargar perfiles personalizados
            val profilesJson = prefs.getString(KEY_PROFILES, "[]")
            if (!profilesJson.isNullOrEmpty()) {
                val jsonArray = JSONArray(profilesJson)
                for (i in 0 until jsonArray.length()) {
                    val profileJson = jsonArray.getJSONObject(i)
                    val profile = AppProfile.fromJson(profileJson)
                    profileCache[profile.packageName] = profile
                }
            }
            
            // Cargar perfiles por defecto si existen
            prefs.getString(KEY_DEFAULT_GAMING_PROFILE, null)?.let { json ->
                defaultGamingProfile = AppProfile.fromJson(JSONObject(json))
            }
            
            prefs.getString(KEY_DEFAULT_GENERAL_PROFILE, null)?.let { json ->
                defaultGeneralProfile = AppProfile.fromJson(JSONObject(json))
            }
            
            Log.d(TAG, "Loaded ${profileCache.size} profiles from storage")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error loading profiles from storage", e)
        }
    }
    
    /**
     * Obtiene estadísticas de uso de perfiles
     */
    fun getProfileUsageStats(): ProfileUsageStats {
        val customProfiles = profileCache.values.filter { it.isCustom }
        val profilesByLevel = customProfiles.groupBy { it.filteringLevel }
        
        return ProfileUsageStats(
            totalCustomProfiles = customProfiles.size,
            aggressiveProfiles = profilesByLevel[FilteringLevel.AGGRESSIVE]?.size ?: 0,
            balancedProfiles = profilesByLevel[FilteringLevel.BALANCED]?.size ?: 0,
            conservativeProfiles = profilesByLevel[FilteringLevel.CONSERVATIVE]?.size ?: 0,
            disabledProfiles = profilesByLevel[FilteringLevel.DISABLED]?.size ?: 0
        )
    }
}

/**
 * Perfil de una aplicación con configuraciones de filtrado
 */
data class AppProfile(
    val packageName: String,
    val appName: String,
    val filteringLevel: FilteringLevel,
    val enabledCategories: Set<AdCategory>,
    val customBlockedDomains: List<String>,
    val whitelistedDomains: List<String>,
    val isCustom: Boolean,
    val lastModified: Long
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("packageName", packageName)
            put("appName", appName)
            put("filteringLevel", filteringLevel.name)
            put("enabledCategories", JSONArray(enabledCategories.map { it.name }))
            put("customBlockedDomains", JSONArray(customBlockedDomains))
            put("whitelistedDomains", JSONArray(whitelistedDomains))
            put("isCustom", isCustom)
            put("lastModified", lastModified)
        }
    }
    
    companion object {
        fun fromJson(json: JSONObject): AppProfile {
            val categoriesArray = json.getJSONArray("enabledCategories")
            val enabledCategories = mutableSetOf<AdCategory>()
            for (i in 0 until categoriesArray.length()) {
                try {
                    enabledCategories.add(AdCategory.valueOf(categoriesArray.getString(i)))
                } catch (e: IllegalArgumentException) {
                    Log.w("AppProfile", "Unknown category: ${categoriesArray.getString(i)}")
                }
            }
            
            val blockedArray = json.optJSONArray("customBlockedDomains")
            val customBlockedDomains = mutableListOf<String>()
            blockedArray?.let {
                for (i in 0 until it.length()) {
                    customBlockedDomains.add(it.getString(i))
                }
            }
            
            val whitelistArray = json.optJSONArray("whitelistedDomains")
            val whitelistedDomains = mutableListOf<String>()
            whitelistArray?.let {
                for (i in 0 until it.length()) {
                    whitelistedDomains.add(it.getString(i))
                }
            }
            
            return AppProfile(
                packageName = json.getString("packageName"),
                appName = json.getString("appName"),
                filteringLevel = FilteringLevel.valueOf(json.getString("filteringLevel")),
                enabledCategories = enabledCategories,
                customBlockedDomains = customBlockedDomains,
                whitelistedDomains = whitelistedDomains,
                isCustom = json.getBoolean("isCustom"),
                lastModified = json.getLong("lastModified")
            )
        }
    }
}

/**
 * Niveles de filtrado
 */
enum class FilteringLevel {
    DISABLED,      // No filtrar nada
    CONSERVATIVE,  // Solo anuncios obvios
    BALANCED,      // Filtrado equilibrado (por defecto)
    AGGRESSIVE     // Filtrado agresivo
}

/**
 * Estadísticas de uso de perfiles
 */
data class ProfileUsageStats(
    val totalCustomProfiles: Int,
    val aggressiveProfiles: Int,
    val balancedProfiles: Int,
    val conservativeProfiles: Int,
    val disabledProfiles: Int
)
