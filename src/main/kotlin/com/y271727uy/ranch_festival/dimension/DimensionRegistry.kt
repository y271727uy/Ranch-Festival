package com.y271727uy.ranch_festival.dimension

import java.util.Collections
import java.util.IdentityHashMap
import java.util.LinkedHashSet
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import org.jetbrains.annotations.Nullable

object DimensionRegistry {
    private val definitions: MutableSet<DimensionDefinition> = LinkedHashSet()

    @Volatile
    private var definitionsSnapshot: Set<DimensionDefinition> = emptySet()

    @Volatile
    private var byDimensionCache: Map<ResourceKey<Level>, DimensionDefinition> = emptyMap()

    @Volatile
    private var syncableDimensionsCache: List<ResourceKey<Level>> = emptyList()

    @Volatile
    private var byInvitationCache: Map<Item, DimensionDefinition>? = null

    @JvmStatic
    @Synchronized
    fun register(definition: DimensionDefinition): DimensionDefinition {
        if (definitions.add(definition)) {
            definitionsSnapshot = Collections.unmodifiableSet(LinkedHashSet(definitions))

            val dimMap = HashMap<ResourceKey<Level>, DimensionDefinition>(definitions.size)
            val syncable = ArrayList<ResourceKey<Level>>(definitions.size)
            for (def in definitions) {
                val dim = def.structureDimension ?: continue
                dimMap.putIfAbsent(dim, def)
                if (dim != Level.OVERWORLD) {
                    syncable.add(dim)
                }
            }
            byDimensionCache = dimMap
            syncableDimensionsCache = Collections.unmodifiableList(syncable)
            byInvitationCache = null
        }
        return definition
    }

    @JvmStatic
    @Nullable
    fun findByDimension(dimension: ResourceKey<Level>?): DimensionDefinition? {
        if (dimension == null) {
            return null
        }
        return byDimensionCache[dimension]
    }

    @JvmStatic
    @Nullable
    fun findByInvitation(itemStack: ItemStack?): DimensionDefinition? {
        if (itemStack == null || itemStack.isEmpty) {
            return null
        }
        return getOrBuildInvitationIndex()[itemStack.item]
    }

    @JvmStatic
    fun syncableDimensions(): List<ResourceKey<Level>> = syncableDimensionsCache

    @JvmStatic
    @Suppress("unused")
    fun all(): Set<DimensionDefinition> = definitionsSnapshot

    private fun getOrBuildInvitationIndex(): Map<Item, DimensionDefinition> {
        val existing = byInvitationCache
        if (existing != null) {
            return existing
        }

        synchronized(this) {
            val rechecked = byInvitationCache
            if (rechecked != null) {
                return rechecked
            }

            val index = IdentityHashMap<Item, DimensionDefinition>(definitions.size)
            for (definition in definitions) {
                val item = definition.getInvitationItem() ?: continue
                index.putIfAbsent(item, definition)
            }
            byInvitationCache = index
            return index
        }
    }
}
