package storm.mixin;

import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import storm.Storm;

@Mixin(GameRenderer.class)
public class AspectMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void storm$zoom(net.minecraft.client.render.Camera cam, float td, boolean changing, CallbackInfoReturnable<Float> cir) {
        if (changing) cir.setReturnValue(cir.getReturnValue() / Storm.zoom());
    }

    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
    private void storm$aspect(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        float r = Storm.aspect();
        if (r > 0) cir.getReturnValue().m00(cir.getReturnValue().m11() / r);
    }
}
