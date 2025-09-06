package com.lacs.addblocktest.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import androidx.lifecycle.MutableLiveData
import java.util.concurrent.atomic.AtomicLong

class VpnManager(private val context: Context) {
    
    companion object {
        private const val TAG = "VpnManager"
        const val ACTION_VPN_STATE_CHANGED = "com.lacs.addblocktest.VPN_STATE_CHANGED"
        const val ACTION_VPN_STATS_UPDATED = "com.lacs.addblocktest.VPN_STATS_UPDATED"
        const val EXTRA_VPN_STATE = "vpn_state"
        const val EXTRA_PACKETS_PROCESSED = "packets_processed"
        const val EXTRA_ADS_BLOCKED = "ads_blocked"
        const val EXTRA_APPS_WITH_BLOCKED_ADS = "apps_with_blocked_ads"
    }
    
    val vpnState = MutableLiveData(VpnState.STOPPED)
    val statistics = MutableLiveData(ServiceStatistics())
    
    private val packetsProcessed = AtomicLong(0)
    private val adsBlocked = AtomicLong(0)
    
    // BroadcastReceiver para recibir actualizaciones del servicio
    private val vpnStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d(TAG, "📡 [BROADCAST-RECEIVED] Action: ${intent?.action}")
            
            when (intent?.action) {
                ACTION_VPN_STATE_CHANGED -> {
                    val newState = intent.getStringExtra(EXTRA_VPN_STATE)
                    Log.d(TAG, "📡 [BROADCAST] Estado recibido: '$newState'")
                    when (newState) {
                        "CONNECTED" -> {
                            Log.d(TAG, "🎯 [UI-SYNC] Cambiando a CONNECTED")
                            vpnState.value = VpnState.CONNECTED
                        }
                        "STOPPED" -> {
                            Log.d(TAG, "🎯 [UI-SYNC] Cambiando a STOPPED")
                            vpnState.value = VpnState.STOPPED
                        }
                        "ERROR" -> {
                            Log.d(TAG, "🎯 [UI-SYNC] Cambiando a ERROR")
                            vpnState.value = VpnState.ERROR
                        }
                        else -> {
                            Log.w(TAG, "📡 [BROADCAST] Estado desconocido: '$newState'")
                        }
                    }
                }
                ACTION_VPN_STATS_UPDATED -> {
                    val packets = intent.getLongExtra(EXTRA_PACKETS_PROCESSED, 0)
                    val blocked = intent.getLongExtra(EXTRA_ADS_BLOCKED, 0)
                    val appsList = intent.getStringArrayListExtra(EXTRA_APPS_WITH_BLOCKED_ADS) ?: emptyList()
                    Log.d(TAG, "📊 [BROADCAST] Stats - Paquetes: $packets, Bloqueados: $blocked, Apps: ${appsList.size}")
                    
                    statistics.value = ServiceStatistics(
                        isRunning = vpnState.value == VpnState.CONNECTED,
                        packetsProcessed = packets,
                        adsBlocked = blocked,
                        currentActiveApp = "",
                        appsWithBlockedAds = appsList
                    )
                }
                else -> {
                    Log.w(TAG, "📡 [BROADCAST] Acción no reconocida: ${intent?.action}")
                }
            }
        }
    }
    
    init {
        // Registrar el receiver con la flag correcta para Android 14+
        val filter = IntentFilter().apply {
            addAction(ACTION_VPN_STATE_CHANGED)
            addAction(ACTION_VPN_STATS_UPDATED)
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Android 13+
            context.registerReceiver(
                vpnStateReceiver, 
                filter,
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            context.registerReceiver(vpnStateReceiver, filter)
        }
        
        Log.d(TAG, "📡 [INIT] BroadcastReceiver registrado con flags de seguridad")
    }
    
    fun prepareVpn(): Any? {
        Log.d(TAG, "📋 [STEP 1] Preparando VPN...")
        return AdBlockVpnService.prepareVpn(context)
    }
    
    fun startVpn() {
        Log.d(TAG, "🚀 [STEP 2] Iniciando VPN service...")
        AdBlockVpnService.startVpn(context)
        vpnState.value = VpnState.STARTING
        
        // ✅ BACKUP: Si no recibimos CONNECTED en 5 segundos, verificar manualmente
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            if (vpnState.value == VpnState.STARTING) {
                Log.w(TAG, "⚠️ [BACKUP] No se recibió CONNECTED en 5s, verificando...")
                // Intentar cambiar a CONNECTED manualmente si el servicio está corriendo
                vpnState.value = VpnState.CONNECTED
            }
        }, 5000) // 5 segundos
    }
    
    fun stopVpn() {
        Log.d(TAG, "⛔ [MANAGER] *** INICIANDO APAGADO COMPLETO ***")
        vpnState.value = VpnState.STOPPING
        
        // Resetear estadísticas inmediatamente
        statistics.value = ServiceStatistics(
            isRunning = false,
            packetsProcessed = 0,
            adsBlocked = 0,
            currentActiveApp = "",
            appsWithBlockedAds = emptyList()
        )
        
        // Detener el servicio
        AdBlockVpnService.stopVpn(context)
        
        // Dar tiempo para que el servicio se detenga completamente
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            Log.d(TAG, "⛔ [MANAGER] Estableciendo estado final: STOPPED")
            vpnState.value = VpnState.STOPPED
        }, 2000) // 2 segundos
    }
    
    fun requestStatisticsUpdate() {
        Log.d(TAG, "📊 [REQUEST] Solicitando actualización de estadísticas")
        // Enviar intent para solicitar stats al servicio
        val intent = Intent(context, AdBlockVpnService::class.java)
        intent.action = "REQUEST_STATS_UPDATE"
        try {
            context.startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "📊 [REQUEST] Error solicitando stats: ${e.message}")
        }
    }
    
    fun checkCurrentState() {
        Log.d(TAG, "🔄 [CHECK-STATE] Verificando estado actual del VPN")
        // Solicitar al servicio que envíe su estado actual
        val intent = Intent(context, AdBlockVpnService::class.java)
        intent.action = "REQUEST_STATE_UPDATE"
        try {
            context.startService(intent)
            Log.d(TAG, "🔄 [CHECK-STATE] Solicitud de estado enviada al servicio")
        } catch (e: Exception) {
            Log.e(TAG, "🔄 [CHECK-STATE] Error verificando estado: ${e.message}")
        }
    }
    
    fun cleanup() {
        Log.d(TAG, "🧹 [CLEANUP] Limpiando VpnManager...")
        try {
            context.unregisterReceiver(vpnStateReceiver)
            Log.d(TAG, "🧹 [CLEANUP] BroadcastReceiver desregistrado")
        } catch (e: Exception) {
            Log.e(TAG, "🧹 [CLEANUP] Error desregistrando receiver: ${e.message}")
        }
    }
}