package com.rednetwork.holograms.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class TextUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private TextUtil() {
    }

    public static Component parse(String raw) {
        return parse(raw, Map.of());
    }

    public static Component parse(String raw, Map<String, String> placeholders) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        String text = raw;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            text = text.replace(entry.getKey(), entry.getValue());
        }
        if (text.indexOf('&') >= 0 && text.indexOf('<') < 0) {
            return LEGACY.deserialize(text);
        }
        try {
            return MINI_MESSAGE.deserialize(text);
        } catch (Exception ignored) {
            return Component.text(text);
        }
    }

    public static Component parseItemText(String raw) {
        return parse(raw).decoration(TextDecoration.ITALIC, false);
    }

    public static List<Component> parseItemLore(List<String> lines) {
        List<Component> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            result.add(parseItemText(line));
        }
        return result;
    }

    public static String stripMiniMessageTags(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("<[^>]+>", "");
    }
}
