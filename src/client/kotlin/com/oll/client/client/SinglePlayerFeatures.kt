package com.oll.client.client

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.animal.Animal
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.component.SwingAnimation
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import java.util.IdentityHashMap
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Small, offline-only quality-of-life features.
 * F6: outline passive animals and dropped items.
 * F7: place blocks beneath the player's forward path (uses hotbar blocks).
 */
object SinglePlayerFeatures {
    private const val KEY_F6 = 295
    private const val KEY_F7 = 296

    private val togglePassiveEsp: KeyMapping = KeyMappingHelper.registerKeyMapping(
        KeyMapping(
            "key.oll-client.passive_esp",
            InputConstants.Type.KEYBOARD,
            KEY_F6,
            KeyMapping.Category.MISC
        )
    )

    private val toggleScaffold: KeyMapping = KeyMappingHelper.registerKeyMapping(
        KeyMapping(
            "key.oll-client.scaffold",
            InputConstants.Type.KEYBOARD,
            KEY_F7,
            KeyMapping.Category.MISC
        )
    )

    private var initialized = false
    private var passiveEspEnabled = false
    private var scaffoldEnabled = false
    private var scaffoldCooldown = 0

    // Keep each entity's previous client glow value so disabling ESP restores it.
    private val previousGlow = IdentityHashMap<Entity, Boolean>()

    fun initialize() {
        if (initialized) return
        initialized = true

        ClientTickEvents.END_CLIENT_TICK.register { client -> tick(client) }
    }

    private fun tick(client: Minecraft) {
        // This is the hard gate. No feature logic executes outside a private,
        // unpublished integrated-server world.
        if (!SinglePlayer.isAllowed(client)) {
            passiveEspEnabled = false
            scaffoldEnabled = false
            scaffoldCooldown = 0
            restoreGlow()
            return
        }

        while (togglePassiveEsp.consumeClick()) {
            if (client.gui.screen() == null) {
                passiveEspEnabled = !passiveEspEnabled
                if (!passiveEspEnabled) restoreGlow()
            }
        }

        while (toggleScaffold.consumeClick()) {
            if (client.gui.screen() == null) {
                scaffoldEnabled = !scaffoldEnabled
            }
        }

        if (passiveEspEnabled) {
            updatePassiveEsp(client)
        } else {
            restoreGlow()
        }

        if (scaffoldCooldown > 0) scaffoldCooldown--
        if (scaffoldEnabled && client.gui.screen() == null && scaffoldCooldown == 0) {
            placeScaffoldBlock(client)
        }
    }

    /** Outlines only passive animals and dropped items; no player/hostile targeting. */
    private fun updatePassiveEsp(client: Minecraft) {
        val level = client.level ?: return
        val seenThisTick = HashSet<Entity>()

        for (entity in level.entitiesForRendering()) {
            if (entity === client.player) continue
            if (entity !is Animal && entity !is ItemEntity) continue

            seenThisTick.add(entity)
            if (!previousGlow.containsKey(entity)) {
                previousGlow[entity] = entity.hasGlowingTag()
            }
            entity.setGlowingTag(true)
        }

        // Restore entities that left the loaded/renderable world.
        val staleEntities = previousGlow.keys.filter { it !in seenThisTick }
        for (entity in staleEntities) {
            val oldValue = previousGlow.remove(entity) ?: false
            entity.setGlowingTag(oldValue)
        }
    }

    private fun restoreGlow() {
        for ((entity, oldValue) in previousGlow) {
            entity.setGlowingTag(oldValue)
        }
        previousGlow.clear()
    }

    private fun placeScaffoldBlock(client: Minecraft) {
        val player = client.player ?: return
        val level = client.level ?: return
        val gameMode = client.gameMode ?: return
        if (player.isSpectator()) return

        val movement = player.getDeltaMovement()
        val horizontalSpeed = hypot(movement.x, movement.z)
        if (horizontalSpeed < 0.025) return

        val forwardX = movement.x / horizontalSpeed
        val forwardZ = movement.z / horizontalSpeed
        val target = BlockPos(
            floor(player.getX() + forwardX * 0.72).toInt(),
            floor(player.getY()).toInt() - 1,
            floor(player.getZ() + forwardZ * 0.72).toInt()
        )

        if (!level.getBlockState(target).canBeReplaced()) return

        val hit = findSupportFace(client, target) ?: return
        val inventory = player.getInventory()
        val blockSlot = findBlockSlot(player) ?: return
        val originalSlot = inventory.getSelectedSlot()

        scaffoldCooldown = 3
        inventory.setSelectedSlot(blockSlot)
        try {
            gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit)
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false)
        } finally {
            inventory.setSelectedSlot(originalSlot)
        }
    }

    private fun findBlockSlot(player: net.minecraft.client.player.LocalPlayer): Int? {
        val inventory = player.getInventory()
        for (slot in 0 until 9) {
            val stack = inventory.getItem(slot)
            if (!stack.isEmpty && stack.getItem() is BlockItem) {
                return slot
            }
        }
        return null
    }

    /** Finds a neighboring solid/non-replaceable block face to click into the target cell. */
    private fun findSupportFace(client: Minecraft, target: BlockPos): BlockHitResult? {
        val level = client.level ?: return null
        val directions = arrayOf(
            Direction.NORTH,
            Direction.SOUTH,
            Direction.WEST,
            Direction.EAST,
            Direction.DOWN,
            Direction.UP
        )

        for (side in directions) {
            val supportPos = target.relative(side)
            val supportState = level.getBlockState(supportPos)
            if (supportState.isAir || supportState.canBeReplaced()) continue

            val face = side.opposite
            val hitLocation = Vec3(
                supportPos.getX() + 0.5 + face.stepX * 0.5,
                supportPos.getY() + 0.5 + face.stepY * 0.5,
                supportPos.getZ() + 0.5 + face.stepZ * 0.5
            )
            return BlockHitResult(hitLocation, face, supportPos, false)
        }

        return null
    }
}
