package com.lacs.addblocktest.vpn

import org.junit.Test
import org.junit.Assert.*

/**
 * Test básico para VPN components
 */
class VpnManagerTest {
    
    @Test
    fun testVpnStateEnum() {
        // Verificar que todos los estados están definidos
        val states = VpnState.values()
        assertTrue(states.contains(VpnState.STOPPED))
        assertTrue(states.contains(VpnState.STARTING))
        assertTrue(states.contains(VpnState.CONNECTED))
        assertTrue(states.contains(VpnState.STOPPING))
        assertTrue(states.contains(VpnState.ERROR))
    }
    
    @Test
    fun testServiceStatistics() {
        val stats = ServiceStatistics(
            isRunning = true,
            packetsProcessed = 100,
            adsBlocked = 5
        )
        
        // Verificar que las estadísticas se crean correctamente
        assertEquals(100L, stats.packetsProcessed)
        assertEquals(5L, stats.adsBlocked)
        assertTrue(stats.isRunning)
    }
    
    @Test
    fun testAdBlockingBasics() {
        val stats = ServiceStatistics(
            isRunning = true,
            packetsProcessed = 200,
            adsBlocked = 10
        )
        
        // Verificar que se pueden procesar paquetes y bloquear ads
        assertEquals(200L, stats.packetsProcessed)
        assertEquals(10L, stats.adsBlocked)
        assertTrue(stats.isRunning)
    }
}
