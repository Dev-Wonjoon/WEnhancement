package net.wEnhancement.item

import com.google.gson.JsonParser
import net.wEnhancement.util.ConfiguredItem
import net.wEnhancement.util.HeadDefinition
import net.wEnhancement.util.HeadType
import net.wEnhancement.util.Text
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta
import java.net.URI
import java.util.Base64
import java.util.UUID

class ItemBuilder {
    fun build(configuredItem: ConfiguredItem, amount: Int = 1): ItemStack {
        val material = Material.matchMaterial(configuredItem.material.uppercase())
            ?: Material.STONE

        val item = ItemStack(material, amount.coerceAtLeast(1))
        val meta = item.itemMeta ?: return item

        if(configuredItem.name != null) {
            meta.setDisplayName(Text.color(configuredItem.name))
        }

        if(configuredItem.lore.isNotEmpty()) {
            meta.lore = Text.color(configuredItem.lore)
        }

        if(configuredItem.customModelData != null) {
            meta.setCustomModelData(configuredItem.customModelData)
        }

        if(meta is SkullMeta && configuredItem.head != null) {
            applyHead(meta, configuredItem.head)
        }

        item.itemMeta = meta
        return item
    }

    private fun applyHead(meta: SkullMeta, head: HeadDefinition) {
        when (head.type) {
            HeadType.PLAYER -> {
                val profile = Bukkit.createPlayerProfile(head.value)
                meta.ownerProfile = profile
            }

            HeadType.TEXTURE -> {
                applyTexture(meta, head.value)
            }
        }
    }

    private fun applyTexture(meta: SkullMeta, textureBase64: String) {
        runCatching {
            val decoded = String(
                Base64.getDecoder().decode(textureBase64),
                Charsets.UTF_8
            )

            val json = JsonParser.parseString(decoded).asJsonObject
            val skinUrl = json
                .getAsJsonObject("textures")
                .getAsJsonObject("SKIN")
                .get("url")
                .asString

            val profile = Bukkit.createPlayerProfile(UUID.randomUUID(), null)
            val textures = profile.textures

            textures.skin = URI(skinUrl).toURL()
            profile.setTextures(textures)

            meta.ownerProfile = profile
        }
    }
}