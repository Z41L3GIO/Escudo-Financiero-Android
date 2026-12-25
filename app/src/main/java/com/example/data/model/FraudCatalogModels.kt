package com.example.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FraudCatalogCvMetrics(
    val precision: Double = 0.0,
    val recall: Double = 0.0,
    val f1: Double = 0.0,
    val fpr: Double = 0.0
)

@Serializable
data class FraudCatalogStats(
    val version: String = "3.0.0",
    val updatedAt: String = "",
    val totalMessages: Int = 0,
    val fraudCount: Int = 0,
    val legitCount: Int = 0,
    val categoriesCount: Int = 0,
    val archetypesCount: Int = 0,
    val channels: Map<String, Int> = emptyMap(),
    val cvMetrics: FraudCatalogCvMetrics = FraudCatalogCvMetrics(),
    val sources: List<String> = emptyList()
)

@Serializable
data class FraudCategorySpec(
    val id: String = "",
    val label: String = "",
    val shortLabel: String = "",
    val severity: String = "alta",
    val icon: String = "",
    val description: String = "",
    val legalBasis: String = "",
    val verdictTitle: String = "",
    val accion: String = "",
    val actions: List<String> = emptyList(),
    val count: Int = 0,
    val source: String = ""
)

@Serializable
data class FraudArchetype(
    val id: String = "",
    val cat: String = "",
    val title: String = "",
    val channel: String = "",
    val severity: String = "alta",
    val source: String = "",
    val tactics: List<String> = emptyList(),
    val example: String = "",
    val explanation: String = "",
    val tokens: List<String> = emptyList()
)

@Serializable
data class FraudMlModel(
    val bias: Double = 0.0,
    val weights: Map<String, Double> = emptyMap(),
    val idf: Map<String, Double> = emptyMap(),
    val catWeights: Map<String, Map<String, Double>> = emptyMap()
)

@Serializable
data class FraudCatalogData(
    @SerialName("VERSION") val version: String = "3.0.0",
    @SerialName("STATS") val stats: FraudCatalogStats = FraudCatalogStats(),
    @SerialName("CATEGORIES") val categories: Map<String, FraudCategorySpec> = emptyMap(),
    @SerialName("ARCHETYPES") val archetypes: List<FraudArchetype> = emptyList(),
    @SerialName("ML_MODEL") val mlModel: FraudMlModel = FraudMlModel()
)
