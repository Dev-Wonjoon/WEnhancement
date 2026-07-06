package net.wEnhancement.command

import net.wEnhancement.WEnhancement
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.entity.Player

class CubeCommand(
    private val plugin: WEnhancement
) : TabExecutor {

    override fun onCommand(
        sender: CommandSender,
        command: Command,
        label: String,
        args: Array<out String>
    ): Boolean {
        if(args.isEmpty()) {
            sender.sendMessage("/cube give <player> <cubeId> [amount]")
            return true
        }

        return when (args[0].lowercase()) {
            "give" -> handleGive(sender, args)
            "reload" -> handleReload(sender)
            "giveunlock" -> handleGiveUnlock(sender, args)
            else -> {
                sender.sendMessage("Unknown subcommand.")
                true
            }
        }
    }

    private fun handleGive(
        sender: CommandSender,
        args: Array<out String>
    ): Boolean {
        if(!sender.hasPermission("cube.give")) {
            sender.sendMessage("You do not have permission.")
            return true
        }

        if(args.size < 3) {
            sender.sendMessage("/cube give <player> <cubeId> [amount]")
            return true
        }

        val target = Bukkit.getPlayerExact(args[1])
        if(target == null) {
            sender.sendMessage("Player not found.")
            return true
        }

        val cubeId = args[2]
        val amount = args.getOrNull(3)?.toIntOrNull()?.coerceAtLeast(1) ?: 1

        val item = plugin.cubeItemService.createCubeItem(cubeId, amount)
        if(item == null) {
            sender.sendMessage("Unknown cube: $cubeId")
            return true
        }

        val leftovers = target.inventory.addItem(item)
        leftovers.values.forEach { leftover ->
            plugin.itemRecoveryService.store(target.uniqueId, leftover)
        }

        sender.sendMessage("Gave $amount x $cubeId to ${target.name}.")
        target.sendMessage("You received $amount x $cubeId.")
        return true
    }

    private fun handleGiveUnlock(
        sender: CommandSender,
        args: Array<out String>
    ): Boolean {
        if(!sender.hasPermission("cube.give")) {
            sender.sendMessage("You do not have permission.")
            return true
        }

        if(args.size < 3) {
            sender.sendMessage("/cube giveunlock <player> <unlockId> [amount]")
            return true
        }

        val target = Bukkit.getPlayerExact(args[1])
        if(target == null) {
            sender.sendMessage("Player not found.")
            return true
        }

        val unlockId = args[2]
        val amount = args.getOrNull(3)?.toIntOrNull()?.coerceAtLeast(1) ?: 1

        val item = plugin.unlockItemService.createUnlockItem(unlockId, amount)
        if(item == null) {
            sender.sendMessage("Unknown unlock item: $unlockId")
            return true
        }

        val leftovers = target.inventory.addItem(item)
        leftovers.values.forEach { leftover ->
            plugin.itemRecoveryService.store(target.uniqueId, leftover)
        }

        sender.sendMessage("Gave $amount x $unlockId to ${target.name}.")
        target.sendMessage("You received $amount x $unlockId.")
        return true
    }

    private fun handleReload(sender: CommandSender): Boolean {
        if(!sender.hasPermission("cube.reload")) {
            sender.sendMessage("You do not have permission.")
            return true
        }

        plugin.reloadConfig()
        plugin.ecoStatSyncService.syncGeneratedOptions()
        plugin.optionRegistry.reload()
        plugin.cubeRegistry.reload()
        plugin.unlockRegistry.reload()
        plugin.guiItemRegistry.reload()
        plugin.guiAnimationRegistry.reload()
        plugin.guiLayoutRegistry.reload()
        val refreshedItems = plugin.potentialRefreshService.refreshOnlinePlayers()

        sender.sendMessage("WEnhancement reloaded. Refreshed $refreshedItems potential item(s).")
        return true
    }

    override fun onTabComplete(
        sender: CommandSender,
        command: Command,
        label: String,
        args: Array<out String>
    ): List<String>? {
        return when(args.size) {
            1 -> listOf("give", "giveunlock", "reload")
                .filter { it.startsWith(args[0], ignoreCase = true)}

            2 -> if (args[0].equals("give", ignoreCase = true) ||
                    args[0].equals("giveunlock", ignoreCase = true)
                )  {
                Bukkit.getOnlinePlayers()
                    .map(Player::getName)
                    .filter { it.startsWith(args[1], ignoreCase = true) }
            } else {
                emptyList()
            }

            3 -> when {
                args[0].equals("give", ignoreCase = true) -> {
                    plugin.cubeRegistry.all()
                        .map { it.id }
                        .filter { it.startsWith(args[2], ignoreCase = true) }
                }

                args[0].equals("giveunlock", ignoreCase = true) -> {
                    plugin.unlockRegistry.all()
                        .map { it.id }
                        .filter { it.startsWith(args[2], ignoreCase = true) }
                }

                else -> emptyList()
            }
            else -> emptyList()
        }
    }
}
