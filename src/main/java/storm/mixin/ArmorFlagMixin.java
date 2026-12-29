package storm.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import storm.Storm;

@Mixin(ArmorFeatureRenderer.class)
public class ArmorFlagMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V";

    @Inject(method = RENDER, at = @At("HEAD"), require = 0)
    private void storm$start(MatrixStack m, VertexConsumerProvider v, int light, BipedEntityRenderState state, float a, float b, CallbackInfo ci) {
        Storm.armorHurt = state.hurt && Storm.armorTint();
    }

    @Inject(method = RENDER, at = @At("RETURN"), require = 0)
    private void storm$end(MatrixStack m, VertexConsumerProvider v, int light, BipedEntityRenderState state, float a, float b, CallbackInfo ci) {
        Storm.armorHurt = false;
    }
}
