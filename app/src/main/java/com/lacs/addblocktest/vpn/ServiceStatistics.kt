package com.lacs.addblocktest.vpn

data class ServiceStatistics(
    val isRunning: Boolean = false,
    val packetsProcessed: Long = 0,
    val adsBlocked: Long = 0,
    val currentActiveApp: String = "",
    val appsWithBlockedAds: List<String> = emptyList()
)