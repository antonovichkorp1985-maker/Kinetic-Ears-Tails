package com.yellowfire.faradayears.client;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Мягкий мост к ветру ProtoManly's Weather (PMWeather): если мод установлен,
 * ветер сэмплируется в позиции игрока и добавляется к силам хвоста.
 * Без PMWeather (или при любой ошибке reflection) возвращает Vec3.ZERO - мод работает как раньше.
 * Чужой код в jar не включается: только reflection во время выполнения.
 */
public final class WindBridge {
    /** Насколько сильно ветер PMWeather влияет на хвост (0..1). */
    private static final double INFLUENCE = 0.22D;
    /** Предохранитель: максимальная добавка ветра к силам симуляции. */
    private static final double MAX_WIND = 0.06D;

    private static boolean resolved;
    private static MethodHandle getWind;

    private WindBridge() {
    }

    public static Vec3 getWind(Vec3 pos, Level level) {
        if (!resolved) {
            resolve();
        }
        if (getWind == null || level == null || pos == null) {
            return Vec3.ZERO;
        }
        try {
            Vec3 w = (Vec3) getWind.invoke(pos, level);
            if (w == null) {
                return Vec3.ZERO;
            }
            double len = w.length();
            if (len < 1.0E-4D) {
                return Vec3.ZERO;
            }
            double scale = INFLUENCE * Math.min(1.0D, len / 0.6D);
            Vec3 scaled = w.scale(scale);
            if (scaled.length() > MAX_WIND) {
                scaled = scaled.normalize().scale(MAX_WIND);
            }
            return scaled;
        } catch (Throwable t) {
            getWind = null;
            return Vec3.ZERO;
        }
    }

    private static void resolve() {
        resolved = true;
        try {
            if (!ModList.get().isLoaded("pmweather")) {
                return;
            }
            Class<?> clazz = Class.forName("dev.protomanly.pmweather.weather.WindEngine");
            getWind = MethodHandles.lookup().findStatic(clazz, "getWind",
                    MethodType.methodType(Vec3.class, Vec3.class, Level.class));
        } catch (Throwable t) {
            getWind = null;
        }
    }
}
