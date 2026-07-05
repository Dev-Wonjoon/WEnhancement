package net.wEnhancement.unlock

import net.wEnhancement.item.ItemBuilder
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin

class UnlockItemService(
    plugin: JavaPlugin,
    private val unlockRegistry: UnlockRegistry
) {
    private val unlockIdKey = NamespacedKey(plugin, "unlock_id")
    private val itemBuilder = ItemBuilder()

    fun createUnlockItem(unlockId: String, amount: Int): ItemStack? {
        val unlock = unlockRegistry.get(unlockId) ?: return null
        val item = itemBuilder.build(unlock.item, amount)

        val meta = item.itemMeta ?: return item
        meta.persistentDataContainer.set(
            unlockIdKey,
            PersistentDataType.STRING,
            unlockId
        )

        item.itemMeta = meta
        return item
    }

    fun readUnlockId(item: ItemStack?): String? {
        if(item == null || item.type.isAir) return null
        val meta = item.itemMeta ?: return null

        return meta.persistentDataContainer.get(
            unlockIdKey,
            PersistentDataType.STRING
        )
    }

    fun readUnlockDefinition(item: ItemStack?): UnlockDefinition? {
        val unlockId = readUnlockId(item) ?: return null
        return unlockRegistry.get(unlockId)
    }

    fun isUnlockItem(item: ItemStack?): Boolean {
        return readUnlockId(item) != null
    }
}