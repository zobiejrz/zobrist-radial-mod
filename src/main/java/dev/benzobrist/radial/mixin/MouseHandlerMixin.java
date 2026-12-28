package dev.benzobrist.radial.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.benzobrist.radial.client.RadialWheel;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * While the wheel is open, the mouse moves its cursor and the camera stays put. The priority puts this around other
 * mods' wrappers of the same call, so an open wheel comes before whatever they do with the mouse.
 */
@Mixin(value = MouseHandler.class, priority = 1100)
public abstract class MouseHandlerMixin {
	@WrapOperation(
			method = "turnPlayer",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V")
	)
	private void radial$moveWheelCursor(LocalPlayer player, double xo, double yo, Operation<Void> original) {
		if (RadialWheel.isOpen()) {
			RadialWheel.turn(xo, yo);
		} else {
			original.call(player, xo, yo);
		}
	}
}
