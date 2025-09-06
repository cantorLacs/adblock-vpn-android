package com.lacs.addblocktest

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Observer
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.lacs.addblocktest.vpn.VpnManager
import com.lacs.addblocktest.vpn.VpnState
import com.lacs.addblocktest.vpn.ServiceStatistics
import java.util.Timer
import java.util.TimerTask

class MainActivity : AppCompatActivity() {
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    // VPN Manager
    private lateinit var vpnManager: VpnManager
    
    // UI Elements
    private lateinit var switchVpn: SwitchMaterial
    private lateinit var ivStatusIcon: ImageView
    private lateinit var tvVpnStatus: TextView
    private lateinit var tvStatusDescription: TextView
    private lateinit var tvAdsBlocked: TextView
    private lateinit var layoutVpnStatus: android.widget.LinearLayout
    
    // Timer para actualizar estadísticas
    private var statsTimer: Timer? = null
    
    // Activity result launcher para permisos VPN
    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            Log.d(TAG, "✅ [PERMISOS] Permisos VPN concedidos")
            vpnManager.startVpn()
        } else {
            Log.d(TAG, "❌ [PERMISOS] Permisos VPN denegados")
            Toast.makeText(this, "Se requieren permisos VPN para funcionar", Toast.LENGTH_LONG).show()
            switchVpn.isChecked = false
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "🏗️ [MAIN] MainActivity creada")
        
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        
        initViews()
        initVpnManager()
        setupObservers()
        setupListeners()
        
        Log.d(TAG, "🎯 [INSTRUCCIONES] Para probar segundo plano:")
        Log.d(TAG, "🎯 [INSTRUCCIONES] 1. Activa VPN")
        Log.d(TAG, "🎯 [INSTRUCCIONES] 2. Cambia a otra app")
        Log.d(TAG, "🎯 [INSTRUCCIONES] 3. Verifica logs - debe seguir procesando")
    }
    
    private fun initViews() {
        Log.d(TAG, "🎨 [UI] Inicializando vistas")
        switchVpn = findViewById(R.id.switchVpn)
        ivStatusIcon = findViewById(R.id.ivStatusIcon)
        tvVpnStatus = findViewById(R.id.tvVpnStatus)
        tvStatusDescription = findViewById(R.id.tvStatusDescription)
        tvAdsBlocked = findViewById(R.id.tvAdsBlocked)
        layoutVpnStatus = findViewById(R.id.layoutVpnStatus)
    }
    
    private fun initVpnManager() {
        Log.d(TAG, "⚙️ [VPN] Inicializando VPN Manager")
        vpnManager = VpnManager(this)
    }
    
    private fun setupObservers() {
        Log.d(TAG, "👀 [OBSERVERS] Configurando observers")
        
        vpnManager.vpnState.observe(this) { state ->
            Log.d(TAG, "📡 [STATE-CHANGE] Estado VPN: $state")
            updateVpnState(state)
        }
        
        vpnManager.statistics.observe(this) { stats ->
            Log.d(TAG, "📊 [STATS-UPDATE] Estadísticas: $stats")
            updateStatistics(stats)
        }
    }
    
    private fun setupListeners() {
        Log.d(TAG, "🎧 [LISTENERS] Configurando listeners")
        
        switchVpn.setOnCheckedChangeListener { _, isChecked ->
            Log.d(TAG, "🔄 [SWITCH] Switch VPN: $isChecked")
            if (isChecked) {
                startVpnConnection()
            } else {
                stopVpnConnection()
            }
        }

    }
    
    private fun startVpnConnection() {
        Log.d(TAG, "🚀 [CONNECTION] Iniciando conexión VPN...")
        
        val prepareIntent = vpnManager.prepareVpn()
        if (prepareIntent != null) {
            Log.d(TAG, "🔑 [PERMISSION] Solicitando permisos VPN...")
            vpnPermissionLauncher.launch(prepareIntent as Intent)
        } else {
            Log.d(TAG, "✅ [PERMISSION] Permisos ya concedidos, iniciando VPN...")
            vpnManager.startVpn()
        }
    }
    
    private fun stopVpnConnection() {
        Log.d(TAG, "⛔ [CONNECTION] Deteniendo conexión VPN...")
        vpnManager.stopVpn()
    }
    
    private fun updateVpnState(state: VpnState) {
        runOnUiThread {
            when (state) {
                VpnState.STOPPED -> {
                    Log.d(TAG, "📱 [UI-UPDATE] Estado: Desconectado")
                    tvVpnStatus.text = "Desconectado"
                    tvStatusDescription.text = "AdBlock VPN desactivado"
                    ivStatusIcon.setImageResource(R.drawable.ic_launcher_foreground)
                    switchVpn.isChecked = false
                    
                    // 🎨 COLORES: Gris para desconectado
                    tvVpnStatus.setTextColor(getColor(R.color.vpn_disconnected))
                    tvStatusDescription.setTextColor(getColor(R.color.vpn_disconnected))
                    layoutVpnStatus.setBackgroundColor(getColor(R.color.bg_disconnected))
                    
                    // ⏹️ DETENER TIMER DE ESTADÍSTICAS
                    stopStatsTimer()
                }
                VpnState.STARTING -> {
                    Log.d(TAG, "📱 [UI-UPDATE] Estado: Conectando...")
                    tvVpnStatus.text = "Conectando..."
                    tvStatusDescription.text = "⚡ Estableciendo conexión VPN..."
                    ivStatusIcon.setImageResource(R.drawable.ic_launcher_foreground)
                    
                    // 🎨 COLORES: Naranja para conectando
                    tvVpnStatus.setTextColor(getColor(R.color.vpn_connecting))
                    tvStatusDescription.setTextColor(getColor(R.color.vpn_connecting))
                    layoutVpnStatus.setBackgroundColor(getColor(R.color.bg_connecting))
                }
                VpnState.CONNECTED -> {
                    Log.d(TAG, "📱 [UI-UPDATE] Estado: ✅ CONECTADO - SEGUNDO PLANO ACTIVO")
                    tvVpnStatus.text = "✅ Conectado"
                    tvStatusDescription.text = "🛡️ AdBlock VPN activo - Bloqueando anuncios"
                    ivStatusIcon.setImageResource(R.drawable.ic_launcher_foreground)
                    switchVpn.isChecked = true
                    
                    // 🎨 COLORES: Verde para conectado
                    tvVpnStatus.setTextColor(getColor(R.color.vpn_connected))
                    tvStatusDescription.setTextColor(getColor(R.color.vpn_connected))
                    layoutVpnStatus.setBackgroundColor(getColor(R.color.bg_connected))
                    
                    // ⏰ INICIAR TIMER DE ESTADÍSTICAS
                    startStatsTimer()
                }
                VpnState.STOPPING -> {
                    Log.d(TAG, "📱 [UI-UPDATE] Estado: Desconectando...")
                    tvVpnStatus.text = "Desconectando..."
                    tvStatusDescription.text = "🔄 Cerrando conexión VPN..."
                    ivStatusIcon.setImageResource(R.drawable.ic_launcher_foreground)
                    
                    // 🎨 COLORES: Rojo naranja para desconectando
                    tvVpnStatus.setTextColor(getColor(R.color.vpn_stopping))
                    tvStatusDescription.setTextColor(getColor(R.color.vpn_stopping))
                    layoutVpnStatus.setBackgroundColor(getColor(R.color.bg_stopping))
                }
                VpnState.ERROR -> {
                    Log.d(TAG, "📱 [UI-UPDATE] Estado: ❌ Error")
                    tvVpnStatus.text = "❌ Error"
                    tvStatusDescription.text = "⚠️ Error en la conexión VPN"
                    ivStatusIcon.setImageResource(R.drawable.ic_launcher_foreground)
                    switchVpn.isChecked = false
                    
                    // 🎨 COLORES: Rojo para error
                    tvVpnStatus.setTextColor(getColor(R.color.vpn_error))
                    tvStatusDescription.setTextColor(getColor(R.color.vpn_error))
                    layoutVpnStatus.setBackgroundColor(getColor(R.color.bg_error))
                    
                    // ⏹️ DETENER TIMER DE ESTADÍSTICAS
                    stopStatsTimer()
                }
            }
        }
    }
    
    private fun updateStatistics(stats: ServiceStatistics) {
        runOnUiThread {
            Log.d(TAG, "📊 [STATS-UPDATE] Recibidas estadísticas - Apps: ${stats.appsWithBlockedAds}")
            
            if (stats.isRunning) {
                // Mostrar lista de apps con anuncios bloqueados en lugar de contador
                if (stats.appsWithBlockedAds.isNotEmpty()) {
                    val appsText = if (stats.appsWithBlockedAds.size == 1) {
                        "🛡️ Anuncios bloqueados en: ${stats.appsWithBlockedAds[0]}"
                    } else {
                        "🛡️ Anuncios bloqueados en ${stats.appsWithBlockedAds.size} apps"
                    }
                    tvAdsBlocked.text = appsText
                    Log.d(TAG, "📊 [UI-UPDATE] Mostrando: $appsText")
                } else {
                    tvAdsBlocked.text = "🛡️ Sin anuncios detectados aún"
                    Log.d(TAG, "📊 [UI-UPDATE] Sin apps con anuncios detectados")
                }
                
                // 🎨 COLORES: Verde para stats activas
                tvAdsBlocked.setTextColor(getColor(R.color.vpn_connected))
                
                if (stats.currentActiveApp.isNotEmpty()) {
                    tvStatusDescription.text = "📱 App activa: ${stats.currentActiveApp}"
                }
            } else {
                tvAdsBlocked.text = "🛡️ VPN desconectado"
                
                // 🎨 COLORES: Gris para stats inactivas
                tvAdsBlocked.setTextColor(getColor(R.color.vpn_disconnected))
            }
        }
    }
    
    private fun startStatsTimer() {
        stopStatsTimer()
        statsTimer = Timer()
        statsTimer?.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                vpnManager.requestStatisticsUpdate()
            }
        }, 1000, 2000) // Actualizar cada 2 segundos
    }
    
    private fun stopStatsTimer() {
        statsTimer?.cancel()
        statsTimer = null
    }
    
    override fun onDestroy() {
        Log.d(TAG, "💥 [LIFECYCLE] MainActivity destruyéndose")
        stopStatsTimer()
        
        // ✅ LIMPIAR VPN MANAGER
        vpnManager.cleanup()
        
        super.onDestroy()
    }
    
    override fun onResume() {
        super.onResume()
        Log.d(TAG, "🔄 [LIFECYCLE] MainActivity onResume - App en primer plano")
    }
    
    override fun onPause() {
        super.onPause()
        Log.d(TAG, "⏸️ [LIFECYCLE] MainActivity onPause - App pasa a segundo plano")
        Log.d(TAG, "🎯 [TEST] *** CAMBIO DE APP - VPN DEBE SEGUIR FUNCIONANDO ***")
    }
}
