package storm.mixin;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.entity.equipment.EquipmentRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import storm.Storm;

@Mixin(EquipmentRenderer.class)
public class ArmorTintMixin {
    @ModifyArg(method = "render*", require = 0, index = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/Model;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V"))
    private int storm$dyed(int overlay) {
        return Storm.armorHurt ? OverlayTexture.getUv(0, true) : overlay;
    }

    @ModifyArg(method = "render*", require = 0, index = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/Model;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;II)V"))
    private int storm$plain(int overlay) {
        return Storm.armorHurt ? OverlayTexture.getUv(0, true) : overlay;
    }
}
