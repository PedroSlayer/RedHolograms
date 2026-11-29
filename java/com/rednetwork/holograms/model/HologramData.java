package com.rednetwork.holograms.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class HologramData {

    private final String id;
    private boolean enabled;
    private String worldName;
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;

    private final List<String> lines = new ArrayList<>();
    private float scaleX;
    private float scaleY;
    private float scaleZ;
    private Display.Billboard billboard;
    private TextDisplay.TextAlignment alignment;
    private boolean shadowed;
    private boolean seeThrough;
    private String background;
    private int lineWidth;
    private float viewRange;
    private int opacity;
    private int interpolationTicks;

    private final Map<EffectType, EffectConfig> effects = new EnumMap<>(EffectType.class);

    public HologramData(String id, String worldName, double x, double y, double z, float yaw, float pitch) {
        this.id = id;
        this.enabled = true;
        this.worldName = worldName;
        this.x = round3(x);
        this.y = round3(y);
        this.z = round3(z);
        this.yaw = round2(yaw);
        this.pitch = round2(pitch);
        this.scaleX = 1.0f;
        this.scaleY = 1.0f;
        this.scaleZ = 1.0f;
        this.billboard = Display.Billboard.CENTER;
        this.alignment = TextDisplay.TextAlignment.CENTER;
        this.shadowed = true;
        this.seeThrough = false;
        this.background = "transparent";
        this.lineWidth = 240;
        this.viewRange = 1.0f;
        this.opacity = -1;
        this.interpolationTicks = 3;
    }

    public String getId() {
        return id;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getWorldName() {
        return worldName;
    }

    public void setWorldName(String worldName) {
        this.worldName = worldName;
    }

    public double getX() {
        return x;
    }

    public void setX(double x) {
        this.x = round3(x);
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = round3(y);
    }

    public double getZ() {
        return z;
    }

    public void setZ(double z) {
        this.z = round3(z);
    }

    public float getYaw() {
        return yaw;
    }

    public void setYaw(float yaw) {
        this.yaw = round2(yaw);
    }

    public float getPitch() {
        return pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = round2(pitch);
    }

    public void setLocation(Location loc) {
        if (loc.getWorld() != null) {
            this.worldName = loc.getWorld().getName();
        }
        this.x = round3(loc.getX());
        this.y = round3(loc.getY());
        this.z = round3(loc.getZ());
        this.yaw = round2(loc.getYaw());
        this.pitch = round2(loc.getPitch());
    }

    public Location toLocation() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        return new Location(world, x, y, z, yaw, pitch);
    }

    public List<String> getLines() {
        return lines;
    }

    public void setLines(List<String> newLines) {
        lines.clear();
        if (newLines != null) {
            lines.addAll(newLines);
        }
    }

    public float getScaleX() {
        return scaleX;
    }

    public float getScaleY() {
        return scaleY;
    }

    public float getScaleZ() {
        return scaleZ;
    }

    public void setScale(float uniform) {
        float clamped = clampScale(uniform);
        this.scaleX = clamped;
        this.scaleY = clamped;
        this.scaleZ = clamped;
    }

    public void setScale(float x, float y, float z) {
        this.scaleX = clampScale(x);
        this.scaleY = clampScale(y);
        this.scaleZ = clampScale(z);
    }

    private float clampScale(float v) {
        return Math.max(0.1f, Math.min(15.0f, v));
    }

    public Display.Billboard getBillboard() {
        return billboard;
    }

    public void setBillboard(Display.Billboard billboard) {
        this.billboard = billboard == null ? Display.Billboard.CENTER : billboard;
    }

    public TextDisplay.TextAlignment getAlignment() {
        return alignment;
    }

    public void setAlignment(TextDisplay.TextAlignment alignment) {
        this.alignment = alignment == null ? TextDisplay.TextAlignment.CENTER : alignment;
    }

    public boolean isShadowed() {
        return shadowed;
    }

    public void setShadowed(boolean shadowed) {
        this.shadowed = shadowed;
    }

    public boolean isSeeThrough() {
        return seeThrough;
    }

    public void setSeeThrough(boolean seeThrough) {
        this.seeThrough = seeThrough;
    }

    public String getBackground() {
        return background;
    }

    public void setBackground(String background) {
        this.background = (background == null || background.isBlank()) ? "transparent" : background.trim();
    }

    public int getLineWidth() {
        return lineWidth;
    }

    public void setLineWidth(int lineWidth) {
        this.lineWidth = Math.max(40, Math.min(2000, lineWidth));
    }

    public float getViewRange() {
        return viewRange;
    }

    public void setViewRange(float viewRange) {
        this.viewRange = Math.max(0.1f, Math.min(10.0f, viewRange));
    }

    public int getOpacity() {
        return opacity;
    }

    public void setOpacity(int opacity) {
        this.opacity = Math.max(-1, Math.min(255, opacity));
    }

    public int getInterpolationTicks() {
        return interpolationTicks;
    }

    public void setInterpolationTicks(int interpolationTicks) {
        this.interpolationTicks = Math.max(0, Math.min(40, interpolationTicks));
    }

    public Map<EffectType, EffectConfig> getEffects() {
        return effects;
    }

    public EffectConfig getEffect(EffectType type) {
        return effects.get(type);
    }

    public boolean hasActiveEffect(EffectType type) {
        EffectConfig cfg = effects.get(type);
        return cfg != null && cfg.isEnabled();
    }

    public boolean hasAnyDynamicTextEffect() {
        if (hasActiveEffect(EffectType.RAINBOW)
            || hasActiveEffect(EffectType.GRADIENT_WAVE)
            || hasActiveEffect(EffectType.TYPEWRITER)) {
            return true;
        }
        for (String line : lines) {
            if (line.contains("{phase}") || line.contains("{online}") || line.contains("{time}") || line.contains("%")) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAnyTransformEffect() {
        return hasActiveEffect(EffectType.PULSE)
            || hasActiveEffect(EffectType.BREATHE)
            || hasActiveEffect(EffectType.FLOAT)
            || hasActiveEffect(EffectType.SPIN)
            || hasActiveEffect(EffectType.SWAY)
            || hasActiveEffect(EffectType.BOUNCE)
            || hasActiveEffect(EffectType.SHAKE)
            || hasActiveEffect(EffectType.ORBIT);
    }

    public HologramData copyAs(String newId, Location loc) {
        HologramData copy = new HologramData(
            newId,
            loc.getWorld() != null ? loc.getWorld().getName() : this.worldName,
            loc.getX(),
            loc.getY(),
            loc.getZ(),
            loc.getYaw(),
            loc.getPitch()
        );
        copy.setEnabled(this.enabled);
        copy.setLines(this.lines);
        copy.setScale(this.scaleX, this.scaleY, this.scaleZ);
        copy.setBillboard(this.billboard);
        copy.setAlignment(this.alignment);
        copy.setShadowed(this.shadowed);
        copy.setSeeThrough(this.seeThrough);
        copy.setBackground(this.background);
        copy.setLineWidth(this.lineWidth);
        copy.setViewRange(this.viewRange);
        copy.setOpacity(this.opacity);
        copy.setInterpolationTicks(this.interpolationTicks);
        for (Map.Entry<EffectType, EffectConfig> entry : this.effects.entrySet()) {
            copy.getEffects().put(entry.getKey(), entry.getValue().copy());
        }
        return copy;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static float round2(float v) {
        return Math.round(v * 100.0f) / 100.0f;
    }
}
