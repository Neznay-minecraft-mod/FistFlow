package com.punchyhands;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/** Логика рук: состояние, смещения, выбор анимации. */
public final class Hand {
    private Hand() { }

    private static final Set<String> HOOKS = new HashSet<>();
    public static float origSwing = 0f;

    private static boolean init;
    private static float lYaw, lPitch;
    private static float tSX, tSY, rSX, rSY;
    private static float vel, sprintB, crouchB, fallB, hurtB;

    public static void hook(String name) {
        if (HOOKS.add(name)) PunchyHands.LOGGER.info("[PunchyHands] hook active: {}", name);
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) { init = false; return; }
        Cfg c = Cfg.I;
        float yaw = p.getYRot(), pit = p.getXRot();
        if (!init) { lYaw = yaw; lPitch = pit; init = true; }
        float dy = Mth.wrapDegrees(yaw - lYaw);
        float dp = pit - lPitch;
        lYaw = yaw; lPitch = pit;
        tSX = Mth.clamp(-dy * 0.004f, -0.12f, 0.12f) * c.swayStrength;
        tSY = Mth.clamp(dp * 0.004f, -0.1f, 0.1f) * c.swayStrength;

        float hv = (float) p.getDeltaMovement().horizontalDistance();
        vel += (Mth.clamp(hv * 4.5f, 0f, 1.6f) - vel) * 0.2f;
        sprintB += ((p.isSprinting() ? 1f : 0f) - sprintB) * 0.2f;
        crouchB += ((p.isCrouching() ? 1f : 0f) - crouchB) * 0.25f;
        float vy = (float) p.getDeltaMovement().y;
        float fallT = (!p.onGround() && vy < -0.45f) ? 1f : 0f;
        fallB += (fallT - fallB) * 0.2f;
        float hurtT = p.getHealth() < 6f ? (6f - p.getHealth()) / 6f : 0f;
        hurtB += (hurtT - hurtB) * 0.1f;
    }

    public static Anim styleFor(ItemStack st) {
        Cfg c = Cfg.I;
        int idx;
        if (st.isEmpty()) idx = c.styleHand;
        else if (st.is(ItemTags.SWORDS)) idx = c.styleSword;
        else if (st.is(ItemTags.AXES)) idx = c.styleAxe;
        else if (st.is(ItemTags.PICKAXES) || st.is(ItemTags.SHOVELS) || st.is(ItemTags.HOES)) idx = c.styleTool;
        else if (st.getItem() instanceof BlockItem) idx = c.styleBlock;
        else idx = c.styleOther;
        return Anim.of(idx);
    }

    /** Нужно ли подменять ванильный взмах. */
    public static boolean customSwing() {
        Cfg c = Cfg.I;
        if (!c.enabled) return false;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return false;
        return styleFor(p.getMainHandItem()) != Anim.VANILLA;
    }

    private static float ease(float t) {
        double sp = Math.max(0.2, Cfg.I.speed);
        return (float) Math.pow(Mth.clamp(t, 0f, 1f), 1.0 / sp);
    }

    /** Применяет анимацию удара. true = ванильный взмах нужно пропустить. */
    public static boolean attack(PoseStack ps, int side, float swing) {
        Cfg c = Cfg.I;
        if (!c.enabled || swing <= 0f) return false;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return false;
        Anim a = styleFor(p.getMainHandItem());
        if (a == Anim.VANILLA) return false;
        hook("attack");
        a.apply(ps, c.mirror ? -side : side, ease(swing), c.amplitude);
        return true;
    }

    /** Базовое положение руки + идле-эффекты. */
    public static void base(PoseStack ps, int side) {
        Cfg c = Cfg.I;
        if (!c.enabled) return;
        if (c.offX != 0f || c.offY != 0f || c.offZ != 0f) ps.translate(side * c.offX, c.offY, c.offZ);
        if (c.roll != 0f) ps.mulPose(Axis.ZP.rotationDegrees(side * c.roll));
        if (c.scale != 1f) ps.scale(c.scale, c.scale, c.scale);

        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        float t = (float) ((System.nanoTime() / 1.0e9) % 10000.0);

        rSX += (tSX - rSX) * 0.25f;
        rSY += (tSY - rSY) * 0.25f;
        if (c.sway) {
            ps.translate(rSX, rSY, 0f);
            ps.mulPose(Axis.YP.rotationDegrees(rSX * 120f));
            ps.mulPose(Axis.XP.rotationDegrees(-rSY * 120f));
        }
        if (c.walkBob && vel > 0.01f) {
            float k = c.walkBobStrength * vel;
            ps.translate(side * (float) Math.sin(t * 8f) * 0.012f * k,
                    -Math.abs((float) Math.cos(t * 8f)) * 0.018f * k, 0f);
            ps.mulPose(Axis.ZP.rotationDegrees(side * (float) Math.sin(t * 8f) * 1.5f * k));
        }
        if (c.breathing) {
            float k = c.breathStrength;
            ps.translate(0f, (float) Math.sin(t * 1.6f) * 0.006f * k, 0f);
            ps.mulPose(Axis.ZP.rotationDegrees(side * (float) Math.sin(t * 1.1f) * 0.8f * k));
        }
        if (c.sprintTilt && sprintB > 0.01f) {
            ps.translate(0f, -0.05f * sprintB, 0.05f * sprintB);
            ps.mulPose(Axis.XP.rotationDegrees(-12f * sprintB));
        }
        if (c.crouchLower && crouchB > 0.01f) {
            ps.translate(0f, -0.06f * crouchB, 0.03f * crouchB);
        }
        if (c.jumpLift && !p.onGround()) {
            float vy = (float) p.getDeltaMovement().y;
            ps.translate(0f, Mth.clamp(-vy * 0.12f, -0.08f, 0.08f), 0f);
        }
        if (c.fallLift && fallB > 0.01f) {
            ps.translate(0f, 0.06f * fallB, 0.02f * fallB);
            ps.mulPose(Axis.XP.rotationDegrees(10f * fallB));
        }
        if (c.hurtShake && hurtB > 0.01f) {
            ps.translate((float) Math.sin(t * 40f) * 0.004f * hurtB, (float) Math.cos(t * 47f) * 0.004f * hurtB, 0f);
        }
        if (c.cooldownDip) {
            float dip = 1f - p.getAttackStrengthScale(0f);
            if (dip > 0.01f) ps.translate(0f, -0.05f * dip, 0.03f * dip);
        }
        if (c.swimTilt && p.isSwimming()) {
            ps.mulPose(Axis.XP.rotationDegrees(-25f));
        }
    }
}
