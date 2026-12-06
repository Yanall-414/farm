package com.example.data

import com.example.domain.AnimalSpecies
import com.example.domain.ArtisanMachineJob
import com.example.domain.FarmAnimalState
import com.example.domain.MachineKind

object LivestockChunkSerializer {
    fun serializeAnimals(animals: List<FarmAnimalState>): List<Map<String, Any>> =
        animals.take(24).map { a ->
            mapOf(
                "id" to a.id,
                "species" to a.species.name,
                "name" to a.name.take(32),
                "ageDays" to a.ageDays.toLong(),
                "daysSinceProduce" to a.daysSinceProduce.toLong(),
                "hearts" to a.hearts.toLong(),
                "fedToday" to a.fedToday,
                "pettedToday" to a.pettedToday,
                "productReady" to a.productReady,
                "largeProduct" to a.largeProduct,
                "x" to a.x.toDouble(),
                "z" to a.z.toDouble(),
                "yawDeg" to a.yawDeg.toDouble(),
            )
        }

    fun parseAnimals(raw: List<Map<String, Any>>?): List<FarmAnimalState> =
        raw?.mapNotNull { m ->
            val id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val species = AnimalSpecies.fromRaw(m["species"] as? String)
            FarmAnimalState(
                id = id,
                species = species,
                name = (m["name"] as? String)?.takeIf { it.isNotBlank() } ?: species.displayName,
                ageDays = (m["ageDays"] as? Number)?.toInt() ?: 0,
                daysSinceProduce = (m["daysSinceProduce"] as? Number)?.toInt() ?: 0,
                hearts = ((m["hearts"] as? Number)?.toInt() ?: 1).coerceIn(0, 5),
                fedToday = m["fedToday"] as? Boolean ?: false,
                pettedToday = m["pettedToday"] as? Boolean ?: false,
                productReady = m["productReady"] as? Boolean ?: false,
                largeProduct = m["largeProduct"] as? Boolean ?: false,
                x = (m["x"] as? Number)?.toFloat() ?: -10.0f,
                z = (m["z"] as? Number)?.toFloat() ?: -15.5f,
                yawDeg = (m["yawDeg"] as? Number)?.toFloat() ?: 0f,
            )
        }.orEmpty()

    fun serializeMachines(jobs: List<ArtisanMachineJob>): List<Map<String, Any>> =
        jobs.take(40).map { j ->
            mapOf(
                "nodeId" to j.nodeId,
                "machineKind" to j.machineKind.name,
                "inputItemId" to j.inputItemId,
                "outputItemId" to j.outputItemId,
                "outputQty" to j.outputQty.toLong(),
                "startTotalGameMinutes" to j.startTotalGameMinutes.toDouble(),
                "durationGameMinutes" to j.durationGameMinutes.toDouble(),
                "repeatable" to j.repeatable,
            )
        }

    fun parseMachines(raw: List<Map<String, Any>>?): List<ArtisanMachineJob> =
        raw?.mapNotNull { m ->
            val nodeId = (m["nodeId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val kind = MachineKind.fromRaw(m["machineKind"] as? String) ?: return@mapNotNull null
            val inputId = (m["inputItemId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val outputId = (m["outputItemId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            ArtisanMachineJob(
                nodeId = nodeId,
                machineKind = kind,
                inputItemId = inputId,
                outputItemId = outputId,
                outputQty = ((m["outputQty"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                startTotalGameMinutes = (m["startTotalGameMinutes"] as? Number)?.toFloat() ?: 0f,
                durationGameMinutes = (m["durationGameMinutes"] as? Number)?.toFloat() ?: 60f,
                repeatable = m["repeatable"] as? Boolean ?: false,
            )
        }.orEmpty()
}
