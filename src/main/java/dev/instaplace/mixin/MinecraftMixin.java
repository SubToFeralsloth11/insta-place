package dev.instaplace.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Block placement with no cooldown while the use key is held, without double placing on a single click.
 *
 * Vanilla places once per click, then repeats every 4 ticks while the key is held. Removing the delay outright
 * makes a normal click place two or three blocks, because the hold check runs in the same tick as the click.
 * Here the first placement of a press keeps a short grace delay; once the key is still down after it,
 * every following placement has no delay, so holding places a block every tick.
 */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    /** Ticks the key must stay down after the first placement before rapid placing starts (vanilla repeat gap). */
    @Unique private static final int GRACE_TICKS = 4;

    @Shadow private int rightClickDelay;
    @Shadow public LocalPlayer player;
    @Shadow @Final public Options options;

    /** Consecutive ticks the use key has been held, 0 on the tick it goes down. */
    @Unique private int instaplace$heldTicks = -1;

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void instaplace$trackHold(CallbackInfo ci) {
        instaplace$heldTicks = options.keyUse.isDown() ? instaplace$heldTicks + 1 : -1;
    }

    @Inject(method = "startUseItem", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;rightClickDelay:I", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void instaplace$setDelay(CallbackInfo ci) {
        if (player == null || !(player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof BlockItem
                || player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof BlockItem)) {
            return;
        }
        // A fresh press (or a click shorter than a tick, where the key already reads as up) gets the grace delay.
        rightClickDelay = instaplace$heldTicks < GRACE_TICKS ? GRACE_TICKS : 0;
    }
}
