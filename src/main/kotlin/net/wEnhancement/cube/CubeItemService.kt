package net.wEnhancement.cube

import net.wEnhancement.item.ItemBuilder
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin

class CubeItemService(
    plugin: JavaPlugin,
    private val cubeRegistry: CubeRegistry
) {
    private val cubeIdKey = NamespacedKey(plugin, "cube_id")
    private val itemBuilder = ItemBuilder()

    fun createCubeItem(cubeId: String, amount: Int): ItemStack? {
        val cube = cubeRegistry.get(cubeId) ?: return null
        val item = itemBuilder.build(cube.item, amount)

        val meta = item.itemMeta ?: return item
        meta.persistentDataContainer.set(
            cubeIdKey,
            PersistentDataType.STRING,
            cubeId
        )

        item.itemMeta = meta
        return item
    }

    fun readCubeId(item: ItemStack?): String? {
        if(item == null || item.type.isAir) return null

        val meta = item.itemMeta ?: return null

        return meta.persistentDataContainer.get(
            cubeIdKey,
            PersistentDataType.STRING,
        )
    }

    fun readCubeDefinition(item: ItemStack?): CubeDefinition? {
        val cubeId = readCubeId(item) ?: return null
        return cubeRegistry.get(cubeId)
    }

    fun isCubeItem(item: ItemStack?): Boolean {
        return readCubeId(item) != null
    }
}