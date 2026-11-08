package com.yellowfire.faradayears.util;

import net.minecraft.network.chat.Component;

/**
 * Локализация: игроко-видимые строки берутся из lang-файлов
 * (assets/faradayears/lang/: en_us, ru_ru, fr_fr, de_de).
 * Component.translatable работает и на клиенте, и на сервере.
 */
public final class Texts {

    private Texts() {
    }

    public static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    public static Component tc(String key, Object... args) {
        return Component.translatable(key, args);
    }
}
