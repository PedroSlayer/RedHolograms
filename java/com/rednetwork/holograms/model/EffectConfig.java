package com.rednetwork.holograms.model;

import java.util.Locale;

public class EffectConfig {

    private final EffectType type;
    private boolean enabled;
    private double speed;
    private double amplitude;
    private String axis;
    private String color1;
    private String color2;
    private String particle;
    private double radius;

    public EffectConfig(EffectType type) {
        this.type = type;
        this.enabled = true;
        this.speed = type.getDefaultSpeed();
        this.amplitude = type.getDefaultAmplitude();
        this.axis = "Y";
        this.color1 = "#FC4369";
        this.color2 = "#FCD04F";
        this.particle = "END_ROD";
        this.radius = 0.9;
    }

    public EffectType getType() {
        return type;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public double getSpeed() {
        return speed;
    }

    public void setSpeed(double speed) {
        this.speed = Math.max(0.05, Math.min(50.0, speed));
    }

    public double getAmplitude() {
        return amplitude;
    }

    public void setAmplitude(double amplitude) {
        this.amplitude = Math.max(0.01, Math.min(10.0, amplitude));
    }

    public String getAxis() {
        return axis;
    }

    public void setAxis(String axis) {
        if (axis == null) {
            return;
        }
        String up = axis.trim().toUpperCase(Locale.ROOT);
        if (up.equals("X") || up.equals("Y") || up.equals("Z")) {
            this.axis = up;
        }
    }

    public String getColor1() {
        return color1;
    }

    public void setColor1(String color1) {
        if (color1 != null && !color1.isBlank()) {
            this.color1 = color1.trim();
        }
    }

    public String getColor2() {
        return color2;
    }

    public void setColor2(String color2) {
        if (color2 != null && !color2.isBlank()) {
            this.color2 = color2.trim();
        }
    }

    public String getParticle() {
        return particle;
    }

    public void setParticle(String particle) {
        if (particle != null && !particle.isBlank()) {
            this.particle = particle.trim().toUpperCase(Locale.ROOT);
        }
    }

    public double getRadius() {
        return radius;
    }

    public void setRadius(double radius) {
        this.radius = Math.max(0.2, Math.min(8.0, radius));
    }

    public EffectConfig copy() {
        EffectConfig copy = new EffectConfig(type);
        copy.enabled = this.enabled;
        copy.speed = this.speed;
        copy.amplitude = this.amplitude;
        copy.axis = this.axis;
        copy.color1 = this.color1;
        copy.color2 = this.color2;
        copy.particle = this.particle;
        copy.radius = this.radius;
        return copy;
    }
}
