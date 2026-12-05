package com.punchyhands;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** Стили анимации удара. t = 0..1, s = сторона руки (+1 правая / -1 левая), a = амплитуда. */
public enum Anim {
    VANILLA("Ванильная"), PUNCH("Удар"), JAB("Джеб"), HOOK("Хук"), UPPERCUT("Апперкот"),
    SLASH("Рубящий"), STAB("Укол"), SMASH("Сокрушение"), SPIN("Вращение"), WHIP("Хлыст"),
    CHOP("Топор"), TWIST("Штопор"), BOUNCE("Пружина"), WAVE("Волна"), POKE("Тычок"), SWEEP("Взмах"),
    BACKHAND("Backhand"), DROP("Падение"), ROLL("Перекат"), SHAKE("Тряска"), ARC("Дуга"), SLAM("Слэм");

    public final String label;

    Anim(String label) { this.label = label; }

    public static Anim of(int i) {
        Anim[] v = values();
        if (i < 0 || i >= v.length) return VANILLA;
        return v[i];
    }

    private static void tr(PoseStack ps, float x, float y, float z, float a) { ps.translate(x * a, y * a, z * a); }
    private static void rx(PoseStack ps, float d, float a) { ps.mulPose(Axis.XP.rotationDegrees(d * a)); }
    private static void ry(PoseStack ps, float d, float a) { ps.mulPose(Axis.YP.rotationDegrees(d * a)); }
    private static void rz(PoseStack ps, float d, float a) { ps.mulPose(Axis.ZP.rotationDegrees(d * a)); }

    public void apply(PoseStack ps, int s, float t, float a) {
        final float pi = (float) Math.PI;
        float bump = (float) Math.sin(t * pi);
        float out = (float) Math.sin(Math.sqrt(t) * pi);
        float snap = (float) Math.sin(t * t * pi);
        float fast = (float) Math.sin(Math.min(1f, t * 1.7f) * pi);
        float fade = 1f - t;
        switch (this) {
            case VANILLA -> { }
            case PUNCH -> { tr(ps, 0, 0.05f * out, -0.7f * out, a); rx(ps, -12 * out, a); }
            case JAB -> { tr(ps, 0, 0.02f * fast, -0.45f * fast, a); rx(ps, -6 * fast, a); }
            case HOOK -> {
                tr(ps, -s * 0.45f * out, 0, -0.4f * out, a);
                ry(ps, s * 40 * out, a);
                rz(ps, -s * 20 * out, a);
            }
            case UPPERCUT -> {
                tr(ps, 0, -0.1f * bump + 0.55f * out, -0.35f * out, a);
                rx(ps, -70 * out, a);
            }
            case SLASH -> {
                tr(ps, -s * 0.3f * out, 0.1f * bump, -0.15f * bump, a);
                rz(ps, -s * 60 * bump, a);
                rx(ps, -40 * out, a);
            }
            case STAB -> {
                tr(ps, 0, 0.1f * out, -0.5f * out, a);
                rx(ps, -75 * out, a);
            }
            case SMASH -> {
                tr(ps, 0, 0.4f * bump, -0.3f * snap, a);
                rx(ps, -100 * bump, a);
            }
            case SPIN -> {
                tr(ps, 0, 0, -0.2f * bump, a);
                rz(ps, s * 360 * t, a);
            }
            case WHIP -> {
                ry(ps, -s * 90 * bump, a);
                rx(ps, -30 * bump, a);
                rz(ps, s * 40 * (float) Math.sin(t * 2 * pi), a);
            }
            case CHOP -> {
                tr(ps, 0, 0.35f * bump, -0.2f * out, a);
                rx(ps, -80 * snap, a);
            }
            case TWIST -> {
                tr(ps, 0, 0, -0.55f * out, a);
                rz(ps, s * 180 * t, a);
            }
            case BOUNCE -> {
                tr(ps, 0, 0.3f * Math.abs((float) Math.sin(t * 2 * pi)) * fade, -0.2f * out, a);
            }
            case WAVE -> {
                tr(ps, -s * 0.2f * (float) Math.sin(t * 3 * pi) * fade, 0, 0, a);
                rz(ps, s * 30 * (float) Math.sin(t * 4 * pi) * fade, a);
            }
            case POKE -> {
                tr(ps, 0, 0, -0.3f * snap, a);
                rx(ps, -10 * snap, a);
            }
            case SWEEP -> {
                tr(ps, -s * 0.5f * bump, 0, -0.1f * bump, a);
                ry(ps, -s * 60 * bump, a);
                rz(ps, s * 15 * bump, a);
            }
            case BACKHAND -> {
                tr(ps, s * 0.35f * out, 0.05f * bump, -0.4f * out, a);
                ry(ps, -s * 35 * out, a);
                rz(ps, s * 25 * out, a);
            }
            case DROP -> {
                tr(ps, 0, -0.35f * bump, 0.1f * bump, a);
                rx(ps, 25 * bump, a);
            }
            case ROLL -> {
                tr(ps, 0, 0.05f * bump, -0.3f * out, a);
                rx(ps, -360 * t, a);
            }
            case SHAKE -> {
                tr(ps, (float) Math.sin(t * 14 * pi) * 0.05f * fade, (float) Math.cos(t * 11 * pi) * 0.03f * fade, -0.25f * out, a);
                rz(ps, s * (float) Math.sin(t * 12 * pi) * 12 * fade, a);
            }
            case ARC -> {
                tr(ps, -s * 0.35f * (float) Math.sin(t * pi * 2) * fade, 0.3f * bump, -0.3f * out, a);
                rz(ps, -s * 50 * (float) Math.sin(t * pi * 2), a);
            }
            case SLAM -> {
                float up = (float) Math.sin(Math.min(1f, t * 2f) * pi * 0.5f);
                float down = t < 0.5f ? 0f : (float) Math.sin((t - 0.5f) * 2f * pi);
                tr(ps, 0, 0.5f * up * fade - 0.15f * down, -0.5f * down, a);
                rx(ps, -90 * up * fade + 40 * down, a);
            }
        }
    }
}
