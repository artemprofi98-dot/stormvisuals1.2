package storm.mixin;

import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import storm.Storm;

@Mixin(ClientWorld.Properties.class)
public class SkyMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void storm$time(CallbackInfoReturnable<Long> cir) {
        long t = Storm.skyTime();
        if (t >= 0) cir.setReturnValue(t);
    }
}
