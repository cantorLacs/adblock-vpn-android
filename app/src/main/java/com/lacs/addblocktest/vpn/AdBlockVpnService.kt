package com.lacs.addblocktest.vpn

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import com.lacs.addblocktest.R
import com.lacs.addblocktest.blacklist.DomainBlacklistManager
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Resultado del análisis de un paquete para detectar anuncios
 */
data class PacketAnalysisResult(
    val shouldBlock: Boolean = false,
    val domain: String = "",
    val appName: String = ""
)

class AdBlockVpnService : VpnService() {
    
    companion object {
        private const val TAG = "AdBlockVpnService"
        private const val NOTIFICATION_ID = 1001
        private const val NOTIFICATION_CHANNEL_ID = "vpn_channel"
        private const val ACTION_STOP_VPN = "STOP_VPN"
        
        fun prepareVpn(context: Context): Intent? {
            Log.d(TAG, "🔑 Preparando permisos VPN...")
            return prepare(context)
        }
        
        fun startVpn(context: Context) {
            Log.d(TAG, "🚀 Iniciando servicio VPN...")
            val intent = Intent(context, AdBlockVpnService::class.java)
            context.startForegroundService(intent)
        }
        
        fun stopVpn(context: Context) {
            Log.d(TAG, "⛔ [COMPANION] Enviando comando STOP_VPN...")
            val intent = Intent(context, AdBlockVpnService::class.java)
            intent.action = ACTION_STOP_VPN
            context.startService(intent) // Usar startService para comandos
        }
    }
    
    private var vpnInterface: ParcelFileDescriptor? = null
    private var vpnInput: FileInputStream? = null
    private var vpnOutput: FileOutputStream? = null
    private val isRunning = AtomicBoolean(false)
    private val packetsProcessed = AtomicLong(0)
    private val adsBlocked = AtomicLong(0)
    
    // Domain blacklist manager para detección real de anuncios
    private lateinit var domainBlacklistManager: DomainBlacklistManager
    
    // Lista de apps con anuncios bloqueados (para evitar duplicados)
    private val appsWithBlockedAds = mutableSetOf<String>()
    
    // Thread para procesamiento de paquetes
    private var packetProcessingThread: Thread? = null
    
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "🏗️ [SERVICIO] onCreate - Servicio VPN creado")
        
        // Inicializar el gestor de blacklist para detección real de anuncios
        domainBlacklistManager = DomainBlacklistManager(this)
        Log.d(TAG, "🛡️ [BLACKLIST] Domain blacklist manager inicializado")
        
        createNotificationChannel()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        Log.d(TAG, "▶️ [SERVICIO] onStartCommand - Acción: $action")
        
        when (action) {
            ACTION_STOP_VPN -> {
                Log.d(TAG, "🛑 [SERVICIO] Recibido comando STOP_VPN")
                stopVpn()
                return START_NOT_STICKY
            }
            "REQUEST_STATS_UPDATE" -> {
                Log.d(TAG, "📊 [SERVICIO] Solicitando actualización de estadísticas")
                sendStatsUpdate()
                return START_NOT_STICKY
            }
            else -> {
                Log.d(TAG, "🚀 [SERVICIO] Comando START_VPN")
                if (!isRunning.get()) {
                    startVpn()
                }
                return START_STICKY
            }
        }
    }
    
    override fun onDestroy() {
        Log.d(TAG, "💥 [SERVICIO] onDestroy - Limpiando servicio...")
        stopVpn()
        super.onDestroy()
    }
    
    private fun startVpn() {
        try {
            Log.d(TAG, "🔧 [VPN-INIT] Configurando interface VPN...")
            
            val builder = Builder()
                .setSession("AdBlockVPN")
                .addAddress("10.0.0.2", 24)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("8.8.8.8")
                .addDnsServer("8.8.4.4")
            
            Log.d(TAG, "🔧 [VPN-INIT] Estableciendo interface...")
            vpnInterface = builder.establish()
            
            if (vpnInterface != null) {
                Log.d(TAG, "✅ [VPN-INIT] Interface VPN establecida exitosamente")
                
                vpnInput = FileInputStream(vpnInterface!!.fileDescriptor)
                vpnOutput = FileOutputStream(vpnInterface!!.fileDescriptor)
                
                isRunning.set(true)
                
                val notification = createNotification()
                if (Build.VERSION.SDK_INT >= 34) { // Android 14+
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                
                Log.d(TAG, "🎯 [VPN-READY] *** VPN ACTIVO - PROCESANDO PAQUETES ***")
                Log.d(TAG, "🔍 [DEBUG] Cambiar entre apps para ver si sigue funcionando...")
                
                // ✅ NOTIFICAR A LA UI QUE ESTÁ CONECTADO (con delay para asegurar que receiver esté listo)
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    sendStateUpdate("CONNECTED")
                    sendStatsUpdate() // ✅ ENVIAR ESTADÍSTICAS INICIALES
                }, 1000) // 1 segundo de delay
                
                packetProcessingThread = Thread {
                    processPackets()
                }
                packetProcessingThread?.start()
                
            } else {
                Log.e(TAG, "❌ [ERROR] No se pudo establecer la interface VPN")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "💥 [ERROR] Error iniciando VPN: ${e.message}", e)
        }
    }
    
    private fun stopVpn() {
        Log.d(TAG, "🛑 [VPN-STOP] *** INICIANDO PROCESO DE APAGADO COMPLETO ***")
        
        // PASO 1: Marcar como no ejecutándose para detener bucles
        isRunning.set(false)
        Log.d(TAG, "🛑 [STEP-1] isRunning establecido a FALSE")
        
        // PASO 2: Interrumpir y esperar el thread de procesamiento
        try {
            packetProcessingThread?.let { thread ->
                Log.d(TAG, "🛑 [STEP-2] Interrumpiendo thread de procesamiento...")
                thread.interrupt()
                
                // Dar tiempo al thread para terminar
                val maxWaitTime = 3000L // 3 segundos máximo
                val startTime = System.currentTimeMillis()
                
                while (thread.isAlive && (System.currentTimeMillis() - startTime) < maxWaitTime) {
                    Log.d(TAG, "🛑 [STEP-2] Esperando que termine el thread...")
                    Thread.sleep(100)
                }
                
                if (thread.isAlive) {
                    Log.w(TAG, "🛑 [STEP-2] Thread aún vivo después de 3s, forzando...")
                } else {
                    Log.d(TAG, "🛑 [STEP-2] ✅ Thread de procesamiento terminado")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "🛑 [STEP-2] Error interrumpiendo thread: ${e.message}")
        }
        
        // PASO 3: Cerrar streams de manera segura
        try {
            Log.d(TAG, "🛑 [STEP-3] Cerrando streams...")
            
            vpnInput?.let {
                Log.d(TAG, "🛑 [STEP-3] Cerrando vpnInput...")
                it.close()
                vpnInput = null
                Log.d(TAG, "🛑 [STEP-3] ✅ vpnInput cerrado")
            }
            
            vpnOutput?.let {
                Log.d(TAG, "🛑 [STEP-3] Cerrando vpnOutput...")
                it.close()
                vpnOutput = null
                Log.d(TAG, "🛑 [STEP-3] ✅ vpnOutput cerrado")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "🛑 [STEP-3] Error cerrando streams: ${e.message}")
        }
        
        // PASO 4: Cerrar interface VPN
        try {
            vpnInterface?.let {
                Log.d(TAG, "🛑 [STEP-4] Cerrando interface VPN...")
                it.close()
                vpnInterface = null
                Log.d(TAG, "🛑 [STEP-4] ✅ Interface VPN cerrada")
            }
        } catch (e: Exception) {
            Log.e(TAG, "🛑 [STEP-4] Error cerrando interface VPN: ${e.message}")
        }
        
        // PASO 5: Detener foreground service
        try {
            Log.d(TAG, "🛑 [STEP-5] Deteniendo foreground service...")
            stopForeground(true)
            Log.d(TAG, "🛑 [STEP-5] ✅ Foreground service detenido")
        } catch (e: Exception) {
            Log.e(TAG, "🛑 [STEP-5] Error deteniendo foreground: ${e.message}")
        }
        
        // PASO 6: Resetear contadores
        packetsProcessed.set(0)
        adsBlocked.set(0)
        synchronized(appsWithBlockedAds) {
            appsWithBlockedAds.clear()
        }
        packetProcessingThread = null
        Log.d(TAG, "🛑 [STEP-6] ✅ Contadores y lista de apps reseteados")
        
        // PASO 7: Terminar el servicio
        try {
            Log.d(TAG, "🛑 [STEP-7] Terminando servicio...")
            stopSelf()
            Log.d(TAG, "🛑 [STEP-7] ✅ Servicio terminado")
        } catch (e: Exception) {
            Log.e(TAG, "🛑 [STEP-7] Error terminando servicio: ${e.message}")
        }
        
        Log.d(TAG, "🛑 *** APAGADO COMPLETO FINALIZADO ***")
    }
    
    private fun processPackets() {
        Log.d(TAG, "📦 [PACKETS] *** INICIANDO PROCESAMIENTO CON DETECCIÓN REAL DE ANUNCIOS ***")
        val packet = ByteArray(32767)
        
        var debugCounter = 0
        var lastAppCheck = System.currentTimeMillis()
        
        while (isRunning.get() && vpnInput != null && !Thread.currentThread().isInterrupted) {
            try {
                // Verificar cada iteración si debemos parar
                if (!isRunning.get()) {
                    Log.d(TAG, "📦 [PACKETS] 🛑 isRunning=false, terminando bucle...")
                    break
                }
                
                if (Thread.currentThread().isInterrupted) {
                    Log.d(TAG, "📦 [PACKETS] 🛑 Thread interrumpido, terminando bucle...")
                    break
                }
                
                val length = vpnInput!!.read(packet)
                if (length > 0) {
                    packetsProcessed.incrementAndGet()
                    debugCounter++
                    
                    // 🛡️ DETECCIÓN REAL: Parsear paquete para buscar DNS
                    val blockResult = analyzePacketForAds(packet, length)
                    
                    if (blockResult.shouldBlock) {
                        adsBlocked.incrementAndGet()
                        
                        Log.d(TAG, "🛡️ [AD-BLOCK] ¡ANUNCIO REAL BLOQUEADO! Total: ${adsBlocked.incrementAndGet()}")
                        Log.d(TAG, "🛡️ [AD-BLOCK] Dominio: ${blockResult.domain} | App: ${blockResult.appName}")
                        Log.d(TAG, "🛡️ [APPS-LIST] Apps con anuncios bloqueados: ${appsWithBlockedAds.size}")
                        // No escribir el paquete al output para bloquearlo
                    } else {
                        // Permitir el paquete
                        vpnOutput?.write(packet, 0, length)
                    }
                    
                    // Log cada 100 paquetes para debug
                    if (debugCounter % 100 == 0) {
                        Log.d(TAG, "📦 [BACKGROUND] 🔄 Paquete #$debugCounter - Total: ${packetsProcessed.get()}")
                        Log.d(TAG, "🎯 [STATUS] VPN funcionando en SEGUNDO PLANO - Bloqueando anuncios reales!")
                        
                        // ✅ ENVIAR ESTADÍSTICAS A LA UI cada 100 paquetes
                        sendStatsUpdate()
                    }
                    
                    // Cada 10 segundos verificar estado
                    if (System.currentTimeMillis() - lastAppCheck > 10000) {
                        Log.d(TAG, "⏰ [ALIVE-CHECK] 💚 VPN SIGUE ACTIVO después de ${packetsProcessed.get()} paquetes")
                        sendStatsUpdate() // ✅ También enviar stats en alive-check
                        lastAppCheck = System.currentTimeMillis()
                    }
                }
            } catch (e: Exception) {
                if (isRunning.get() && !Thread.currentThread().isInterrupted) {
                    Log.e(TAG, "❌ [ERROR] Error procesando paquete: ${e.message}")
                    continue
                } else {
                    Log.d(TAG, "📦 [PACKETS] 🛑 Excepción durante apagado (normal): ${e.message}")
                    break
                }
            }
        }
        
        Log.d(TAG, "📦 [PACKETS] 🏁 *** BUCLE PROCESAMIENTO TERMINADO *** Total: ${packetsProcessed.get()}")
        
        // ✅ NOTIFICAR A LA UI QUE SE DETUVO
        sendStateUpdate("STOPPED")
    }
    
    /**
     * Analiza un paquete para detectar si contiene solicitudes a dominios de anuncios
     */
    private fun analyzePacketForAds(packet: ByteArray, length: Int): PacketAnalysisResult {
        try {
            if (length < 20) return PacketAnalysisResult() // Demasiado pequeño para ser IP
            
            // Parsear header IP
            val version = (packet[0].toInt() shr 4) and 0xF
            if (version != 4) return PacketAnalysisResult() // Solo IPv4 por ahora
            
            val protocol = packet[9].toInt() and 0xFF
            if (protocol != 17) return PacketAnalysisResult() // Solo UDP (DNS típicamente usa UDP)
            
            // Obtener longitud del header IP
            val ihl = (packet[0].toInt() and 0xF) * 4
            if (length < ihl + 8) return PacketAnalysisResult() // Necesario para header UDP
            
            // Parsear header UDP
            val udpOffset = ihl
            val destPort = ((packet[udpOffset + 2].toInt() and 0xFF) shl 8) or 
                          (packet[udpOffset + 3].toInt() and 0xFF)
            
            // Solo analizar tráfico DNS (puerto 53)
            if (destPort != 53) return PacketAnalysisResult()
            
            // Parsear DNS
            val dnsOffset = udpOffset + 8
            if (length < dnsOffset + 12) return PacketAnalysisResult() // Header DNS mínimo
            
            // Extraer preguntas DNS
            val questions = ((packet[dnsOffset + 4].toInt() and 0xFF) shl 8) or 
                           (packet[dnsOffset + 5].toInt() and 0xFF)
            
            if (questions == 0) return PacketAnalysisResult()
            
            // Parsear primera pregunta DNS
            var offset = dnsOffset + 12
            val domain = parseDnsName(packet, offset, length)
            
            if (domain != null) {
                Log.d(TAG, "🔍 [DNS] Analizando dominio: $domain")
                
                // Verificar si el dominio está en la blacklist
                val isBlocked = domainBlacklistManager.isBlocked(domain)
                if (isBlocked) {
                    val category = domainBlacklistManager.getCategory(domain)
                    val appName = getCurrentForegroundApp()
                    
                    Log.d(TAG, "🚫 [BLOCKED] Dominio bloqueado: $domain (categoría: $category)")
                    Log.d(TAG, "📱 [APP-DETECTION] App detectada para dominio bloqueado: '$appName'")
                    
                    // Agregar app a la lista si se detectó correctamente
                    if (appName.isNotEmpty()) {
                        synchronized(appsWithBlockedAds) {
                            val wasAdded = appsWithBlockedAds.add(appName)
                            Log.d(TAG, "📱 [APP-LIST] App '$appName' ${if (wasAdded) "agregada" else "ya existía"}. Total apps: ${appsWithBlockedAds.size}")
                        }
                    } else {
                        Log.w(TAG, "⚠️ [APP-DETECTION] No se pudo detectar la app activa para dominio: $domain")
                    }
                    
                    return PacketAnalysisResult(
                        shouldBlock = true,
                        domain = domain,
                        appName = appName
                    )
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ [ERROR] Error analizando paquete: ${e.message}")
        }
        
        return PacketAnalysisResult()
    }
    
    /**
     * Parsea un nombre de dominio del formato DNS
     */
    private fun parseDnsName(packet: ByteArray, startOffset: Int, packetLength: Int): String? {
        try {
            val domain = StringBuilder()
            var offset = startOffset
            var jumped = false
            var maxJumps = 5
            
            while (offset < packetLength && maxJumps > 0) {
                val length = packet[offset].toInt() and 0xFF
                
                if (length == 0) {
                    // Final del nombre
                    break
                } else if ((length and 0xC0) == 0xC0) {
                    // Puntero de compresión
                    if (!jumped) {
                        offset += 2
                    }
                    val pointer = ((length and 0x3F) shl 8) or (packet[offset - 1].toInt() and 0xFF)
                    offset = pointer
                    jumped = true
                    maxJumps--
                } else {
                    // Etiqueta normal
                    if (domain.isNotEmpty()) {
                        domain.append('.')
                    }
                    
                    if (offset + 1 + length > packetLength) {
                        return null
                    }
                    
                    for (i in 1..length) {
                        domain.append(packet[offset + i].toInt().toChar())
                    }
                    offset += length + 1
                }
            }
            
            return if (domain.isNotEmpty()) domain.toString().lowercase() else null
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ [ERROR] Error parseando DNS name: ${e.message}")
            return null
        }
    }
    
    /**
     * Obtiene el nombre de la app que está en primer plano
     */
    private fun getCurrentForegroundApp(): String {
        try {
            val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val runningTasks = activityManager.getRunningTasks(1)
            
            if (runningTasks.isNotEmpty()) {
                val topActivity = runningTasks[0].topActivity
                val packageName = topActivity?.packageName
                
                if (packageName != null) {
                    return getAppNameFromPackage(packageName)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ [ERROR] No se pudo obtener app en primer plano: ${e.message}")
        }
        return "App Desconocida"
    }
    
    /**
     * Obtiene el nombre legible de una app a partir de su package name
     */
    private fun getAppNameFromPackage(packageName: String): String {
        try {
            val packageManager = packageManager
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            return packageManager.getApplicationLabel(applicationInfo).toString()
        } catch (e: Exception) {
            Log.e(TAG, "❌ [ERROR] No se pudo obtener nombre de app para $packageName: ${e.message}")
            return packageName // Devolver package name si no se puede obtener el nombre
        }
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "VPN Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "AdBlock VPN Service - Funciona en segundo plano"
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        // Usar className string para evitar problemas de compilación circular
        val intent = Intent().apply {
            setClassName(packageName, "com.lacs.addblocktest.MainActivity")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("🛡️ AdBlock VPN Activo")
            .setContentText("🔄 Procesados: ${packetsProcessed.get()} paquetes - Funciona en segundo plano")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
    
    // ===== COMUNICACIÓN CON LA UI =====
    
    private fun sendStateUpdate(state: String) {
        Log.d(TAG, "📡 [BROADCAST] Enviando estado: '$state'")
        try {
            val intent = Intent("com.lacs.addblocktest.VPN_STATE_CHANGED")
            intent.putExtra("vpn_state", state)
            intent.setPackage(packageName) // Asegurar que solo nuestra app reciba el broadcast
            sendBroadcast(intent)
            Log.d(TAG, "📡 [BROADCAST] ✅ Estado '$state' enviado correctamente")
        } catch (e: Exception) {
            Log.e(TAG, "📡 [BROADCAST] ❌ Error enviando estado: ${e.message}")
        }
    }
    
    private fun sendStatsUpdate() {
        val appsList = synchronized(appsWithBlockedAds) {
            appsWithBlockedAds.toList()
        }
        
        Log.d(TAG, "📡 [BROADCAST] Enviando estadísticas: ${packetsProcessed.get()} paquetes, ${adsBlocked.get()} anuncios, ${appsList.size} apps")
        Log.d(TAG, "📡 [BROADCAST] Apps con anuncios: $appsList")
        
        val intent = Intent(VpnManager.ACTION_VPN_STATS_UPDATED)
        intent.putExtra(VpnManager.EXTRA_PACKETS_PROCESSED, packetsProcessed.get())
        intent.putExtra(VpnManager.EXTRA_ADS_BLOCKED, adsBlocked.get())
        intent.putStringArrayListExtra(VpnManager.EXTRA_APPS_WITH_BLOCKED_ADS, ArrayList(appsList))
        intent.setPackage(packageName) // ✅ FALTABA ESTO - Asegurar que solo nuestra app reciba el broadcast
        sendBroadcast(intent)
        Log.d(TAG, "📡 [BROADCAST] ✅ Estadísticas enviadas: ${packetsProcessed.get()} paquetes, ${adsBlocked.get()} bloqueados, ${appsList.size} apps")
    }
}