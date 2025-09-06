package com.lacs.addblocktest.blacklist

import java.util.*
import kotlin.math.*

/**
 * Implementación simple de Bloom Filter para optimizar búsquedas de dominios
 */
class SimpleBloomFilter(
    private val expectedElements: Int,
    private val falsePositiveRate: Double
) {
    
    private val bitArray: BitSet
    private val hashFunctions: Int
    private val bitArraySize: Int
    
    init {
        // Calcular tamaño óptimo del bit array
        bitArraySize = calculateOptimalSize(expectedElements, falsePositiveRate)
        
        // Calcular número óptimo de hash functions
        hashFunctions = calculateOptimalHashFunctions(bitArraySize, expectedElements)
        
        bitArray = BitSet(bitArraySize)
    }
    
    /**
     * Agrega un elemento al bloom filter
     */
    fun add(element: String) {
        val hashes = getHashes(element)
        for (hash in hashes) {
            bitArray.set(hash)
        }
    }
    
    /**
     * Verifica si un elemento podría estar en el set
     * false = definitivamente no está
     * true = podría estar (con posibilidad de false positive)
     */
    fun mightContain(element: String): Boolean {
        val hashes = getHashes(element)
        for (hash in hashes) {
            if (!bitArray.get(hash)) {
                return false
            }
        }
        return true
    }
    
    /**
     * Limpia el bloom filter
     */
    fun clear() {
        bitArray.clear()
    }
    
    /**
     * Obtiene múltiples hash values para un elemento
     */
    private fun getHashes(element: String): IntArray {
        val hashes = IntArray(hashFunctions)
        
        // Usar diferentes seeds para cada hash function
        var hash1 = element.hashCode()
        var hash2 = hash1 ushr 16
        
        for (i in 0 until hashFunctions) {
            hashes[i] = abs((hash1 + i * hash2) % bitArraySize)
        }
        
        return hashes
    }
    
    /**
     * Calcula el tamaño óptimo del bit array
     */
    private fun calculateOptimalSize(expectedElements: Int, falsePositiveRate: Double): Int {
        val size = -(expectedElements * ln(falsePositiveRate)) / (ln(2.0).pow(2))
        return max(1, size.toInt())
    }
    
    /**
     * Calcula el número óptimo de hash functions
     */
    private fun calculateOptimalHashFunctions(bitArraySize: Int, expectedElements: Int): Int {
        val functions = (bitArraySize.toDouble() / expectedElements) * ln(2.0)
        return max(1, min(10, functions.toInt())) // Limitar entre 1 y 10
    }
    
    /**
     * Obtiene estadísticas del bloom filter
     */
    fun getStatistics(): BloomFilterStats {
        val setBits = bitArray.cardinality()
        val fillRatio = setBits.toDouble() / bitArraySize
        val estimatedFalsePositiveRate = fillRatio.pow(hashFunctions.toDouble())
        
        return BloomFilterStats(
            bitArraySize = bitArraySize,
            hashFunctions = hashFunctions,
            setBits = setBits,
            fillRatio = fillRatio,
            estimatedFalsePositiveRate = estimatedFalsePositiveRate
        )
    }
}

/**
 * Estadísticas del Bloom Filter
 */
data class BloomFilterStats(
    val bitArraySize: Int,
    val hashFunctions: Int,
    val setBits: Int,
    val fillRatio: Double,
    val estimatedFalsePositiveRate: Double
)
