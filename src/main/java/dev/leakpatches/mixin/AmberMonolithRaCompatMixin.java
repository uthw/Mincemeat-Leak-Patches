package dev.leakpatches.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Anchor for wrapping AmberMonolithBlockEntity.spawnMobs against Respawning Animals CHUNK_GENERATION blocking. */
@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.block.blockentity.AmberMonolithBlockEntity", remap = false)
public abstract class AmberMonolithRaCompatMixin {}
