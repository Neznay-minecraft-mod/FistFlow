package com.punchyhands;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Настройки мода. Файл: config/punchyhands.json */
public class Cfg {
    public static Cfg I = new Cfg();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // ---- анимации (индексы в Anim) ----
    public boolean enabled = true;
    public int styleHand = 1;   // пустая рука
    public int styleSword = 5;  // мечи
    public int styleAxe = 10;   // топоры
    public int styleTool = 7;   // кирки/лопаты/мотыги
    public int styleBlock = 14; // блоки
    public int styleOther = 1;  // остальное
    public float amplitude = 1f;
    public float speed = 1f;
    public boolean mirror = false;

    // ---- положение ----
    public float offX = 0f, offY = 0f, offZ = 0f;
    public float roll = 0f;
    public float scale = 1f;

    // ---- движение ----
    public boolean sway = true;
    public float swayStrength = 1f;
    public boolean walkBob = true;
    public float walkBobStrength = 1f;
    public boolean breathing = true;
    public float breathStrength = 1f;
    public boolean sprintTilt = true;
    public boolean crouchLower = true;
    public boolean jumpLift = true;
    public boolean fallLift = true;
    public boolean hurtShake = true;
    public boolean cooldownDip = true;
    public boolean swimTilt = true;

    // ---- лодки с сундуком ----
    public boolean boatDetach = true;
    public boolean boatPlaceChest = true;
    public boolean boatSound = true;
    public boolean boatParticles = true;
    public float boatFall = 4f;

    public static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("punchyhands.json");
    }

    public static void load() {
        try {
            Path p = file();
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p)) {
                    Cfg c = GSON.fromJson(r, Cfg.class);
                    if (c != null) I = c;
                }
            } else {
                save();
            }
        } catch (Exception e) {
            PunchyHands.LOGGER.warn("[PunchyHands] config load failed: {}", e.toString());
        }
    }

    public static void save() {
        try {
            Path p = file();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                GSON.toJson(I, w);
            }
        } catch (Exception e) {
            PunchyHands.LOGGER.warn("[PunchyHands] config save failed: {}", e.toString());
        }
    }

    /** 0 = Punchy, 1 = Мягкий, 2 = Дикий, 3 = Ванильный, 4 = сброс всего */
    public static void preset(int n) {
        Cfg keepBoat = I;
        Cfg c = new Cfg();
        c.boatDetach = keepBoat.boatDetach;
        c.boatPlaceChest = keepBoat.boatPlaceChest;
        c.boatSound = keepBoat.boatSound;
        c.boatParticles = keepBoat.boatParticles;
        c.boatFall = keepBoat.boatFall;
        switch (n) {
            case 1 -> {
                c.styleHand = 2; c.styleSword = 15; c.styleAxe = 3; c.styleTool = 14; c.styleBlock = 14; c.styleOther = 2;
                c.amplitude = 0.6f; c.swayStrength = 0.6f; c.walkBobStrength = 0.6f;
            }
            case 2 -> {
                c.styleHand = 4; c.styleSword = 8; c.styleAxe = 7; c.styleTool = 11; c.styleBlock = 12; c.styleOther = 9;
                c.amplitude = 1.5f; c.speed = 1.3f; c.swayStrength = 1.6f; c.walkBobStrength = 1.5f;
            }
            case 3 -> {
                c.styleHand = 0; c.styleSword = 0; c.styleAxe = 0; c.styleTool = 0; c.styleBlock = 0; c.styleOther = 0;
                c.sway = false; c.walkBob = false; c.breathing = false; c.sprintTilt = false; c.crouchLower = false;
                c.jumpLift = false; c.fallLift = false; c.hurtShake = false; c.cooldownDip = false; c.swimTilt = false;
            }
            case 4 -> { c = new Cfg(); }
            default -> { }
        }
        I = c;
    }
}
