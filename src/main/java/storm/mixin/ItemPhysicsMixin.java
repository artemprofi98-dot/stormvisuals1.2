package storm.mixin;

import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import storm.Storm;

@Mixin(ItemEntityRenderer.class)
public class ItemPhysicsMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    @Redirect(method = RENDER, require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V"))
    private void storm$noBob(MatrixStack m, float x, float y, float z) {
        m.translate(x, Storm.physics() ? Storm.itemHeight() : y, z);
    }

    @Redirect(method = RENDER, require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionf;)V"))
    private void storm$flat(MatrixStack m, Quaternionf spin) {
        if (!Storm.physics()) {
            m.multiply(spin);
            return;
        }
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
    }
}
