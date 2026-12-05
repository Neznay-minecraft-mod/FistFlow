package com.punchyhands;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Экран настроек: Esc -> Настройки -> (внизу) Руки (Punchy). */
public class PunchyScreen extends Screen {
    private interface Make { AbstractWidget make(int x, int y, int w); }

    private final Screen parent;
    private final List<List<Make>> pages = new ArrayList<>();
    private final List<String> names = new ArrayList<>();
    private int page = 0;

    public PunchyScreen(Screen parent) {
        super(Component.literal("Punchy Hands"));
        this.parent = parent;
        build();
    }

    // ---------- фабрики виджетов ----------
    private static Make bool(String l, BooleanSupplier g, Consumer<Boolean> s) {
        return (x, y, w) -> Button.builder(Component.literal(l + ": " + (g.getAsBoolean() ? "Вкл" : "Выкл")), bt -> {
            s.accept(!g.getAsBoolean());
            bt.setMessage(Component.literal(l + ": " + (g.getAsBoolean() ? "Вкл" : "Выкл")));
        }).bounds(x, y, w, 20).build();
    }

    private static Make style(String l, IntSupplier g, IntConsumer s) {
        return (x, y, w) -> Button.builder(Component.literal(l + ": " + Anim.of(g.getAsInt()).label), bt -> {
            int n = (g.getAsInt() + 1) % Anim.values().length;
            s.accept(n);
            bt.setMessage(Component.literal(l + ": " + Anim.of(n).label));
        }).bounds(x, y, w, 20).build();
    }

    private static Make slider(String l, double min, double max, DoubleSupplier g, DoubleConsumer s) {
        return (x, y, w) -> new Sl(x, y, w, l, min, max, g.getAsDouble(), s);
    }

    private static Make action(String l, Runnable r) {
        return (x, y, w) -> Button.builder(Component.literal(l), bt -> r.run()).bounds(x, y, w, 20).build();
    }

    private static class Sl extends AbstractSliderButton {
        private final String label;
        private final double min, max;
        private final DoubleConsumer set;

        Sl(int x, int y, int w, String label, double min, double max, double cur, DoubleConsumer set) {
            super(x, y, w, 20, Component.empty(), Math.max(0, Math.min(1, (cur - min) / (max - min))));
            this.label = label;
            this.min = min;
            this.max = max;
            this.set = set;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            double v = min + (max - min) * this.value;
            setMessage(Component.literal(label + ": " + String.format(Locale.ROOT, "%.2f", v)));
        }

        @Override
        protected void applyValue() {
            set.accept(min + (max - min) * this.value);
        }
    }

    // ---------- страницы ----------
    private void add(String name, List<Make> list) {
        names.add(name);
        pages.add(list);
    }

    private void build() {
        List<Make> a = new ArrayList<>();
        a.add(bool("Мод", () -> Cfg.I.enabled, v -> Cfg.I.enabled = v));
        a.add(bool("Зеркалить удар", () -> Cfg.I.mirror, v -> Cfg.I.mirror = v));
        a.add(style("Рука", () -> Cfg.I.styleHand, v -> Cfg.I.styleHand = v));
        a.add(style("Мечи", () -> Cfg.I.styleSword, v -> Cfg.I.styleSword = v));
        a.add(style("Топоры", () -> Cfg.I.styleAxe, v -> Cfg.I.styleAxe = v));
        a.add(style("Инструменты", () -> Cfg.I.styleTool, v -> Cfg.I.styleTool = v));
        a.add(style("Блоки", () -> Cfg.I.styleBlock, v -> Cfg.I.styleBlock = v));
        a.add(style("Прочее", () -> Cfg.I.styleOther, v -> Cfg.I.styleOther = v));
        a.add(slider("Амплитуда", 0.2, 2.0, () -> Cfg.I.amplitude, v -> Cfg.I.amplitude = (float) v));
        a.add(slider("Скорость", 0.5, 2.5, () -> Cfg.I.speed, v -> Cfg.I.speed = (float) v));
        add("Анимации удара (клик = следующий стиль)", a);

        List<Make> b = new ArrayList<>();
        b.add(slider("Сдвиг X", -0.5, 0.5, () -> Cfg.I.offX, v -> Cfg.I.offX = (float) v));
        b.add(slider("Сдвиг Y", -0.5, 0.5, () -> Cfg.I.offY, v -> Cfg.I.offY = (float) v));
        b.add(slider("Сдвиг Z", -0.5, 0.5, () -> Cfg.I.offZ, v -> Cfg.I.offZ = (float) v));
        b.add(slider("Наклон", -45, 45, () -> Cfg.I.roll, v -> Cfg.I.roll = (float) v));
        b.add(slider("Размер рук", 0.5, 1.5, () -> Cfg.I.scale, v -> Cfg.I.scale = (float) v));
        add("Положение рук", b);

        List<Make> m = new ArrayList<>();
        m.add(bool("Инерция камеры", () -> Cfg.I.sway, v -> Cfg.I.sway = v));
        m.add(slider("Сила инерции", 0, 2.5, () -> Cfg.I.swayStrength, v -> Cfg.I.swayStrength = (float) v));
        m.add(bool("Покачивание при ходьбе", () -> Cfg.I.walkBob, v -> Cfg.I.walkBob = v));
        m.add(slider("Сила покачивания", 0, 2.5, () -> Cfg.I.walkBobStrength, v -> Cfg.I.walkBobStrength = (float) v));
        m.add(bool("Дыхание", () -> Cfg.I.breathing, v -> Cfg.I.breathing = v));
        m.add(slider("Сила дыхания", 0, 3, () -> Cfg.I.breathStrength, v -> Cfg.I.breathStrength = (float) v));
        m.add(bool("Наклон при беге", () -> Cfg.I.sprintTilt, v -> Cfg.I.sprintTilt = v));
        m.add(bool("Опускание при приседе", () -> Cfg.I.crouchLower, v -> Cfg.I.crouchLower = v));
        m.add(bool("Движение при прыжке", () -> Cfg.I.jumpLift, v -> Cfg.I.jumpLift = v));
        m.add(bool("Руки вверх при падении", () -> Cfg.I.fallLift, v -> Cfg.I.fallLift = v));
        m.add(bool("Дрожь при низком HP", () -> Cfg.I.hurtShake, v -> Cfg.I.hurtShake = v));
        m.add(bool("Просадка при перезарядке", () -> Cfg.I.cooldownDip, v -> Cfg.I.cooldownDip = v));
        add("Движение и эффекты", m);

        List<Make> o = new ArrayList<>();
        o.add(bool("Сундук отрывается", () -> Cfg.I.boatDetach, v -> Cfg.I.boatDetach = v));
        o.add(bool("Ставить открытый сундук", () -> Cfg.I.boatPlaceChest, v -> Cfg.I.boatPlaceChest = v));
        o.add(bool("Звук открытия", () -> Cfg.I.boatSound, v -> Cfg.I.boatSound = v));
        o.add(bool("Частицы", () -> Cfg.I.boatParticles, v -> Cfg.I.boatParticles = v));
        o.add(slider("Высота падения", 1, 20, () -> Cfg.I.boatFall, v -> Cfg.I.boatFall = (float) v));
        add("Лодки с сундуком (работает в мире/на сервере с модом)", o);

        List<Make> p = new ArrayList<>();
        p.add(action("Пресет: Punchy", () -> applyPreset(0)));
        p.add(action("Пресет: Мягкий", () -> applyPreset(1)));
        p.add(action("Пресет: Дикий", () -> applyPreset(2)));
        p.add(action("Пресет: Ванильный", () -> applyPreset(3)));
        p.add(action("Сбросить всё", () -> applyPreset(4)));
        add("Пресеты", p);
    }

    private void applyPreset(int n) {
        Cfg.preset(n);
        Cfg.save();
        this.rebuildWidgets();
    }

    // ---------- экран ----------
    @Override
    protected void init() {
        int cx = this.width / 2;
        Component tt = Component.literal("FistFlow — настройки рук");
        int tw = this.font.width(tt);
        this.addRenderableWidget(new StringWidget(cx - tw / 2, 10, tw, 12, tt, this.font));
        String pn = (page + 1) + "/" + pages.size() + "  " + names.get(page);
        Component st = Component.literal(pn);
        int sw = this.font.width(st);
        this.addRenderableWidget(new StringWidget(cx - sw / 2, 26, sw, 12, st, this.font));

        List<Make> list = pages.get(page);
        int colW = 150;
        for (int i = 0; i < list.size(); i++) {
            int col = i % 2;
            int row = i / 2;
            int x = cx - 155 + col * 160;
            int y = 46 + row * 24;
            this.addRenderableWidget(list.get(i).make(x, y, colW));
        }

        int by = this.height - 28;
        this.addRenderableWidget(Button.builder(Component.literal("<"), bt -> {
            page = (page - 1 + pages.size()) % pages.size();
            this.rebuildWidgets();
        }).bounds(cx - 155, by, 40, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), bt -> {
            page = (page + 1) % pages.size();
            this.rebuildWidgets();
        }).bounds(cx - 110, by, 40, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Готово"), bt -> this.onClose())
                .bounds(cx + 5, by, 150, 20).build());
    }

    @Override
    public void removed() {
        Cfg.save();
    }

    @Override
    public void onClose() {
        Cfg.save();
        this.minecraft.setScreenAndShow(parent);
    }
}
