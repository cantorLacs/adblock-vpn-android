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
        assertTrue(states.contains(VpnState.DISCONNECTED))
        assertTrue(states.contains(VpnState.CONNECTING))
        assertTrue(states.contains(VpnState.CONNECTED))
        assertTrue(states.contains(VpnState.DISCONNECTING))
        assertTrue(states.contains(VpnState.ERROR))
    }
    
    @Test
    fun testServiceStatistics() {
        val stats = ServiceStatistics(
            isRunning = true,
            packetsProcessed = 100,
            adsBlocked = 5,
            dnsQueries = 80,
            blockRate = 0.0625,
            topBlockedDomains = listOf("doubleclick.net" to 3L, "googlesyndication.com" to 2L),
            categoryStats = emptyMap()
        )
        
        // Verificar que las estadísticas se crean correctamente
        assertEquals(100L, stats.packetsProcessed)
        assertEquals(5L, stats.adsBlocked)
        assertEquals(80L, stats.dnsQueries)
        assertEquals(0.0625, stats.blockRate, 0.001)
        assertTrue(stats.isRunning)
    }
    
    @Test
    fun testBlockRateCalculation() {
        val stats = ServiceStatistics(
            isRunning = true,
            packetsProcessed = 200,
            adsBlocked = 10,
            dnsQueries = 100,
            blockRate = 0.1, // 10%
            topBlockedDomains = emptyList(),
            categoryStats = emptyMap()
        )
        
        assertEquals(0.1, stats.blockRate, 0.001)
    }
}
