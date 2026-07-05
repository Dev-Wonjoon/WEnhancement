package net.wEnhancement.potential

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin

class PotentialPdcStore(
    plugin: JavaPlugin,
) {
    private val gson = Gson()

    private val potentialKey = NamespacedKey(plugin, "potential")
    private val pendingKey = NamespacedKey(plugin, "pending_cube_selection")

    fun readPotential(item: ItemStack?): RolledPotential? {
        if(item == null || item.type.isAir) return null

        val meta = item.itemMeta ?: return null
        val raw = meta.persistentDataContainer.get(potentialKey, PersistentDataType.STRING)
            ?: return null

        return try {
            gson.fromJson(raw, RolledPotential::class.java)
        } catch (_: JsonSyntaxException) {
            null
        }
    }

    fun writePotential(item: ItemStack, potential: RolledPotential) {
        val meta = item.itemMeta ?: return
        val raw = gson.toJson(potential)

        meta.persistentDataContainer.set(
            potentialKey,
            PersistentDataType.STRING,
            raw
        )

        item.itemMeta = meta
    }

    fun hasPotential(item: ItemStack?): Boolean {
        return readPotential(item) != null
    }

    fun clearPotential(item: ItemStack) {
        val meta = item.itemMeta ?: return

        meta.persistentDataContainer.remove(potentialKey)
        item.itemMeta = meta
    }

    fun readPendingSelection(item: ItemStack?): PendingCubeSelection? {
        if(item == null || item.type.isAir) return null

        val meta = item.itemMeta ?: return null
        val raw = meta.persistentDataContainer.get(pendingKey, PersistentDataType.STRING)
            ?: return null

        return try {
            gson.fromJson(raw, PendingCubeSelection::class.java)
        } catch (_: JsonSyntaxException) {
            null
        }
    }

    fun writePendingSelection(item: ItemStack, pending: PendingCubeSelection) {
        val meta = item.itemMeta ?: return
        val raw = gson.toJson(pending)

        meta.persistentDataContainer.set(
            pendingKey,
            PersistentDataType.STRING,
            raw
        )

        item.itemMeta = meta
    }

    fun hasPendingSelection(item: ItemStack?): Boolean {
        return readPendingSelection(item) != null
    }

    fun clearPendingSelection(item: ItemStack) {
        val meta = item.itemMeta ?: return

        meta.persistentDataContainer.remove(pendingKey)
        item.itemMeta = meta
    }
}

