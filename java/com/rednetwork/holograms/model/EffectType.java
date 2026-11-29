package com.rednetwork.holograms.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public enum EffectType {
    PULSE("pulse", "Pulsando (diminuindo e aumentando)", 2.2, 0.18),
    BREATHE("breathe", "Batimento duplo orgânico na escala", 1.8, 0.22),
    FLOAT("float", "Flutuando suavemente para cima e para baixo", 1.6, 0.22),
    SPIN("spin", "Girando continuamente em 360°", 1.4, 1.0),
    SWAY("sway", "Balançando em pêndulo lateral", 1.8, 0.16),
    BOUNCE("bounce", "Quicando com efeito elástico", 2.0, 0.35),
    SHAKE("shake", "Tremendo / vibração rápida", 12.0, 0.04),
    ORBIT("orbit", "Órbita circular suave no plano horizontal", 1.5, 0.25),
    RAINBOW("rainbow", "Cores arco-íris deslizando no texto", 0.35, 1.0),
    GRADIENT_WAVE("gradient-wave", "Gradiente animado de duas cores no texto", 0.45, 1.0),
    TYPEWRITER("typewriter", "Revela o texto letra por letra", 6.0, 1.0),
    PARTICLES("particles", "Anel de partículas orbitando o holograma", 1.8, 0.8);

    private final String key;
    private final String description;
    private final double defaultSpeed;
    private final double defaultAmplitude;

    EffectType(String key, String description, double defaultSpeed, double defaultAmplitude) {
        this.key = key;
        this.description = description;
        this.defaultSpeed = defaultSpeed;
        this.defaultAmplitude = defaultAmplitude;
    }

    public String getKey() {
        return key;
    }

    public String getDescription() {
        return description;
    }

    public double getDefaultSpeed() {
        return defaultSpeed;
    }

    public double getDefaultAmplitude() {
        return defaultAmplitude;
    }

    public static EffectType parse(String raw) {
        if (raw == null) {
            return null;
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if (normalized.equals("bob")) {
            return FLOAT;
        }
        if (normalized.equals("tilt")) {
            return SWAY;
        }
        if (normalized.equals("rotate")) {
            return SPIN;
        }
        if (normalized.equals("gradient")) {
            return GRADIENT_WAVE;
        }
        for (EffectType type : values()) {
            if (type.key.equals(normalized) || type.name().equalsIgnoreCase(normalized)) {
                return type;
            }
        }
        return null;
    }

    public static List<String> allKeys() {
        List<String> keys = new ArrayList<>(values().length);
        for (EffectType type : values()) {
            keys.add(type.key);
        }
        return keys;
    }
}
