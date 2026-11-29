package com.rednetwork.holograms.storage;

import com.rednetwork.holograms.RedHologramsPlugin;
import com.rednetwork.holograms.model.EffectConfig;
import com.rednetwork.holograms.model.EffectType;
import com.rednetwork.holograms.model.HologramData;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HologramStorage {

    private final RedHologramsPlugin plugin;
    private final File file;

    public HologramStorage(RedHologramsPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "holograms.yml");
    }

    public Map<String, HologramData> loadAll() {
        Map<String, HologramData> loaded = new LinkedHashMap<>();
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        if (!file.exists()) {
            saveAll(loaded.values());
            return loaded;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("holograms");
        if (root == null) {
            return loaded;
        }

        for (String id : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(id);
            if (sec == null) {
                continue;
            }
            String world = sec.getString("location.world", "world");
            double x = sec.getDouble("location.x", 0.5);
            double y = sec.getDouble("location.y", 65.0);
            double z = sec.getDouble("location.z", 0.5);
            float yaw = (float) sec.getDouble("location.yaw", 0.0);
            float pitch = (float) sec.getDouble("location.pitch", 0.0);

            HologramData data = new HologramData(id, world, x, y, z, yaw, pitch);
            data.setEnabled(sec.getBoolean("enabled", true));
            data.setLines(sec.getStringList("lines"));

            float sx = (float) sec.getDouble("scale.x", sec.getDouble("scale", 1.0));
            float sy = (float) sec.getDouble("scale.y", sx);
            float sz = (float) sec.getDouble("scale.z", sx);
            data.setScale(sx, sy, sz);

            data.setBillboard(parseBillboard(sec.getString("billboard", "CENTER")));
            data.setAlignment(parseAlignment(sec.getString("alignment", "CENTER")));
            data.setShadowed(sec.getBoolean("shadowed", true));
            data.setSeeThrough(sec.getBoolean("see-through", false));
            data.setBackground(sec.getString("background", "transparent"));
            data.setLineWidth(sec.getInt("line-width", 240));
            data.setViewRange((float) sec.getDouble("view-range", 1.0));
            data.setOpacity(sec.getInt("opacity", -1));
            data.setInterpolationTicks(sec.getInt("interpolation-ticks", 3));

            ConfigurationSection effectsSec = sec.getConfigurationSection("effects");
            if (effectsSec != null) {
                for (String key : effectsSec.getKeys(false)) {
                    EffectType type = EffectType.parse(key);
                    ConfigurationSection eff = effectsSec.getConfigurationSection(key);
                    if (type == null || eff == null) {
                        continue;
                    }
                    EffectConfig cfg = new EffectConfig(type);
                    cfg.setEnabled(eff.getBoolean("enabled", true));
                    cfg.setSpeed(eff.getDouble("speed", type.getDefaultSpeed()));
                    cfg.setAmplitude(eff.getDouble("amplitude", type.getDefaultAmplitude()));
                    cfg.setAxis(eff.getString("axis", "Y"));
                    cfg.setColor1(eff.getString("color1", "#FC4369"));
                    cfg.setColor2(eff.getString("color2", "#FCD04F"));
                    cfg.setParticle(eff.getString("particle", "END_ROD"));
                    cfg.setRadius(eff.getDouble("radius", 0.9));
                    data.getEffects().put(type, cfg);
                }
            }

            loaded.put(id.toLowerCase(Locale.ROOT), data);
        }

        return loaded;
    }

    public void saveAll(Collection<HologramData> holograms) {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
            "RedHolograms - Hologramas com efeitos animados (TextDisplay)",
            "Efeitos disponíveis: pulse, breathe, float, spin, sway, bounce, shake, orbit, rainbow, gradient-wave, typewriter, particles",
            "Placeholders nas linhas: {online}, {max_players}, {world}, {time}, {phase} (fase animada -1.0 a 1.0)"
        ));

        for (HologramData data : holograms) {
            String base = "holograms." + data.getId() + ".";
            yaml.set(base + "enabled", data.isEnabled());
            yaml.set(base + "location.world", data.getWorldName());
            yaml.set(base + "location.x", data.getX());
            yaml.set(base + "location.y", data.getY());
            yaml.set(base + "location.z", data.getZ());
            yaml.set(base + "location.yaw", data.getYaw());
            yaml.set(base + "location.pitch", data.getPitch());
            yaml.set(base + "lines", data.getLines());
            yaml.set(base + "scale.x", round3(data.getScaleX()));
            yaml.set(base + "scale.y", round3(data.getScaleY()));
            yaml.set(base + "scale.z", round3(data.getScaleZ()));
            yaml.set(base + "billboard", data.getBillboard().name());
            yaml.set(base + "alignment", data.getAlignment().name());
            yaml.set(base + "shadowed", data.isShadowed());
            yaml.set(base + "see-through", data.isSeeThrough());
            yaml.set(base + "background", data.getBackground());
            yaml.set(base + "line-width", data.getLineWidth());
            yaml.set(base + "view-range", round2(data.getViewRange()));
            yaml.set(base + "opacity", data.getOpacity());
            yaml.set(base + "interpolation-ticks", data.getInterpolationTicks());

            for (Map.Entry<EffectType, EffectConfig> entry : data.getEffects().entrySet()) {
                EffectConfig cfg = entry.getValue();
                String eBase = base + "effects." + entry.getKey().getKey() + ".";
                yaml.set(eBase + "enabled", cfg.isEnabled());
                yaml.set(eBase + "speed", round3(cfg.getSpeed()));
                yaml.set(eBase + "amplitude", round3(cfg.getAmplitude()));
                if (entry.getKey() == EffectType.SPIN) {
                    yaml.set(eBase + "axis", cfg.getAxis());
                } else if (entry.getKey() == EffectType.GRADIENT_WAVE) {
                    yaml.set(eBase + "color1", cfg.getColor1());
                    yaml.set(eBase + "color2", cfg.getColor2());
                } else if (entry.getKey() == EffectType.PARTICLES) {
                    yaml.set(eBase + "particle", cfg.getParticle());
                    yaml.set(eBase + "radius", round2(cfg.getRadius()));
                    yaml.set(eBase + "color1", cfg.getColor1());
                }
            }
        }

        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao salvar holograms.yml: " + e.getMessage());
        }
    }

    public static Display.Billboard parseBillboard(String raw) {
        if (raw == null) {
            return Display.Billboard.CENTER;
        }
        try {
            return Display.Billboard.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Display.Billboard.CENTER;
        }
    }

    public static TextDisplay.TextAlignment parseAlignment(String raw) {
        if (raw == null) {
            return TextDisplay.TextAlignment.CENTER;
        }
        try {
            return TextDisplay.TextAlignment.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return TextDisplay.TextAlignment.CENTER;
        }
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
