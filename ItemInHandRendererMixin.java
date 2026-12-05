package com.punchyhands.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.punchyhands.Hand;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Хуки на руку от первого лица. Все цели с require = 0:
 * если сигнатура в 26.2 другая — хук тихо пропускается (смотри лог "hook active").
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {

    private static final String PS = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String ARM = "Lnet/minecraft/world/entity/HumanoidArm;";

    // ---- рука с предметом: базовое положение ----
    @Inject(method = "applyItemArmTransform(" + PS + ARM + "F)V", at = @At("TAIL"), require = 0)
    private void punchyhands$base(PoseStack ps, HumanoidArm arm, float equip, CallbackInfo ci) {
        Hand.hook("item-base");
        Hand.base(ps, arm == HumanoidArm.RIGHT ? 1 : -1);
    }

    // ---- рука с предметом: взмах ----
    @Inject(method = "applyItemArmAttackTransform(" + PS + ARM + "F)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void punchyhands$attack(PoseStack ps, HumanoidArm arm, float swing, CallbackInfo ci) {
        if (Hand.attack(ps, arm == HumanoidArm.RIGHT ? 1 : -1, swing)) ci.cancel();
    }

    // ---- пустая рука (имя и тип коллектора зависят от версии, поэтому несколько вариантов) ----
    @ModifyVariable(method = {
            "renderPlayerArm(" + PS + "Lnet/minecraft/client/renderer/MultiBufferSource;IFF" + ARM + ")V",
            "renderPlayerArm(" + PS + "Lnet/minecraft/client/renderer/SubmitNodeCollector;IFF" + ARM + ")V",
            "submitPlayerArm(" + PS + "Lnet/minecraft/client/renderer/SubmitNodeCollector;IFF" + ARM + ")V",
            "submitPlayerArm(" + PS + "Lnet/minecraft/client/renderer/MultiBufferSource;IFF" + ARM + ")V"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private float punchyhands$zeroVanillaSwing(float swing) {
        Hand.origSwing = swing;
        return Hand.customSwing() ? 0f : swing;
    }

    @Inject(method = {
            "renderPlayerArm(" + PS + "Lnet/minecraft/client/renderer/MultiBufferSource;IFF" + ARM + ")V",
            "renderPlayerArm(" + PS + "Lnet/minecraft/client/renderer/SubmitNodeCollector;IFF" + ARM + ")V",
            "submitPlayerArm(" + PS + "Lnet/minecraft/client/renderer/SubmitNodeCollector;IFF" + ARM + ")V",
            "submitPlayerArm(" + PS + "Lnet/minecraft/client/renderer/MultiBufferSource;IFF" + ARM + ")V"
    }, at = @At("HEAD"), require = 0)
    private void punchyhands$emptyArm(PoseStack ps, @Coerce Object collector, int light, float equip, float swing,
                                      HumanoidArm arm, CallbackInfo ci) {
        Hand.hook("empty-arm");
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        Hand.base(ps, side);
        Hand.attack(ps, side, Math.max(swing, Hand.origSwing));
    }

    @Inject(method = {
            "renderPlayerArm(" + PS + "Lnet/minecraft/client/renderer/MultiBufferSource;IFF" + ARM + ")V",
            "renderPlayerArm(" + PS + "Lnet/minecraft/client/renderer/SubmitNodeCollector;IFF" + ARM + ")V",
            "submitPlayerArm(" + PS + "Lnet/minecraft/client/renderer/SubmitNodeCollector;IFF" + ARM + ")V",
            "submitPlayerArm(" + PS + "Lnet/minecraft/client/renderer/MultiBufferSource;IFF" + ARM + ")V"
    }, at = @At("RETURN"), require = 0)
    private void punchyhands$emptyArmEnd(PoseStack ps, @Coerce Object collector, int light, float equip, float swing,
                                         HumanoidArm arm, CallbackInfo ci) {
        Hand.origSwing = 0f;
    }
}
