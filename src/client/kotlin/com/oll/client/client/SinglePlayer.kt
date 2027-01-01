package com.oll.client.client

import net.minecraft.client.Minecraft

/**
 * The single source of truth for whether OLL Client gameplay features may run.
 *
 * This deliberately rejects:
 * - multiplayer servers (there is no integrated server), and
 * - singleplayer worlds that have been opened to LAN (the integrated server is published).
 *
 * Every gameplay feature must call [isAllowed] before doing anything that changes the world.
 */
object SinglePlayer {
    @JvmStatic
    fun isAllowed(client: Minecraft = Minecraft.getInstance()): Boolean {
        if (client.player == null || client.level == null || !client.hasSingleplayerServer()) {
            return false
        }

        val integratedServer = client.getSingleplayerServer() ?: return false
        return !integratedServer.isPublished()
    }
}
