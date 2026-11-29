package com.rednetwork.holograms.manager;

import com.rednetwork.holograms.RedHologramsPlugin;
import com.rednetwork.holograms.model.EffectConfig;
import com.rednetwork.holograms.model.EffectType;
import com.rednetwork.holograms.model.HologramData;
import com.rednetwork.holograms.storage.HologramStorage;
import com.rednetwork.holograms.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HologramManager {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    public static final List<String> PRESETS = List.of("pulse", "spin", "bouncy", "neon", "alert", "clean");

    private final RedHologramsPlugin plugin;
    private final HologramStorage storage;
    private final NamespacedKey hologramIdKey;

    private final Map<String, HologramData> holograms = new LinkedHashMap<>();
    private final Map<String, UUID> spawnedEntities = new ConcurrentHashMap<>();

    public HologramManager(RedHologramsPlugin plugin, HologramStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.hologramIdKey = new NamespacedKey(plugin, "hologram_id");
    }

    public void loadAll() {
        despawnAll();
        cleanupOrphanEntitiesInLoadedWorlds();
        holograms.clear();
        holograms.putAll(storage.loadAll());
        spawnAll();
    }

    public void reload() {
        loadAll();
    }

    public void save() {
        storage.saveAll(holograms.values());
    }

    public void shutdown() {
        despawnAll();
    }

    public Collection<HologramData> getAll() {
        return Collections.unmodifiableCollection(holograms.values());
    }

    public List<String> getIds() {
        List<String> ids = new ArrayList<>(holograms.size());
        for (HologramData data : holograms.values()) {
            ids.add(data.getId());
        }
        return ids;
    }

    public HologramData get(String id) {
        if (id == null) {
            return null;
        }
        return holograms.get(id.toLowerCase(Locale.ROOT));
    }

    public boolean exists(String id) {
        return get(id) != null;
    }

    public TextDisplay getSpawnedEntity(String id) {
        UUID uuid = spawnedEntities.get(id.toLowerCase(Locale.ROOT));
        if (uuid == null) {
            return null;
        }
        Entity entity = Bukkit.getEntity(uuid);
        return (entity instanceof TextDisplay td && td.isValid()) ? td : null;
    }

    public HologramData create(String id, Location loc, List<String> initialLines) {
        String key = id.toLowerCase(Locale.ROOT);
        if (holograms.containsKey(key) || loc == null || loc.getWorld() == null) {
            return null;
        }

        HologramData data = new HologramData(
            id,
            loc.getWorld().getName(),
            loc.getX(),
            loc.getY(),
            loc.getZ(),
            loc.getYaw(),
            loc.getPitch()
        );
        data.setLines(initialLines.isEmpty()
            ? List.of("<#C9CFD4>Edite com /rh setline " + id + " 1 <texto></#C9CFD4>")
            : initialLines
        );
        data.setBillboard(HologramStorage.parseBillboard(plugin.getConfig().getString("settings.default-billboard", "CENTER")));
        data.setAlignment(HologramStorage.parseAlignment(plugin.getConfig().getString("settings.default-alignment", "CENTER")));
        data.setScale((float) plugin.getConfig().getDouble("settings.default-scale", 1.0));
        data.setShadowed(plugin.getConfig().getBoolean("settings.default-shadow", true));
        data.setSeeThrough(plugin.getConfig().getBoolean("settings.default-see-through", false));
        data.setBackground(plugin.getConfig().getString("settings.default-background", "transparent"));
        data.setLineWidth(plugin.getConfig().getInt("settings.default-line-width", 240));
        data.setViewRange((float) plugin.getConfig().getDouble("settings.default-view-range", 1.0));
        data.setInterpolationTicks(plugin.getConfig().getInt("settings.default-interpolation-ticks", 3));

        holograms.put(key, data);
        spawnOrUpdate(data);
        save();
        return data;
    }

    public HologramData cloneHologram(String sourceId, String newId, Location targetLocation) {
        HologramData source = get(sourceId);
        if (source == null || exists(newId) || targetLocation == null || targetLocation.getWorld() == null) {
            return null;
        }
        HologramData copy = source.copyAs(newId, targetLocation);
        holograms.put(newId.toLowerCase(Locale.ROOT), copy);
        spawnOrUpdate(copy);
        save();
        return copy;
    }

    public boolean delete(String id) {
        HologramData removed = holograms.remove(id.toLowerCase(Locale.ROOT));
        if (removed == null) {
            return false;
        }
        despawn(removed.getId());
        save();
        return true;
    }

    public boolean applyPreset(HologramData data, String preset) {
        String p = preset.toLowerCase(Locale.ROOT);
        if (!PRESETS.contains(p)) {
            return false;
        }
        data.getEffects().clear();
        switch (p) {
            case "pulse" -> {
                EffectConfig pulse = new EffectConfig(EffectType.PULSE);
                pulse.setSpeed(2.4);
                pulse.setAmplitude(0.18);
                EffectConfig flt = new EffectConfig(EffectType.FLOAT);
                flt.setSpeed(1.5);
                flt.setAmplitude(0.16);
                data.getEffects().put(EffectType.PULSE, pulse);
                data.getEffects().put(EffectType.FLOAT, flt);
            }
            case "spin" -> {
                EffectConfig spin = new EffectConfig(EffectType.SPIN);
                spin.setSpeed(1.5);
                spin.setAxis("Y");
                EffectConfig flt = new EffectConfig(EffectType.FLOAT);
                flt.setSpeed(1.4);
                flt.setAmplitude(0.18);
                data.getEffects().put(EffectType.SPIN, spin);
                data.getEffects().put(EffectType.FLOAT, flt);
            }
            case "bouncy" -> {
                EffectConfig bounce = new EffectConfig(EffectType.BOUNCE);
                bounce.setSpeed(2.4);
                bounce.setAmplitude(0.32);
                EffectConfig rainbow = new EffectConfig(EffectType.RAINBOW);
                rainbow.setSpeed(0.35);
                data.getEffects().put(EffectType.BOUNCE, bounce);
                data.getEffects().put(EffectType.RAINBOW, rainbow);
            }
            case "neon" -> {
                EffectConfig breathe = new EffectConfig(EffectType.BREATHE);
                breathe.setSpeed(1.8);
                breathe.setAmplitude(0.2);
                EffectConfig wave = new EffectConfig(EffectType.GRADIENT_WAVE);
                wave.setSpeed(0.5);
                wave.setColor1("#9958F3");
                wave.setColor2("#00BAD1");
                EffectConfig particles = new EffectConfig(EffectType.PARTICLES);
                particles.setSpeed(2.0);
                particles.setParticle("END_ROD");
                particles.setRadius(0.95);
                data.getEffects().put(EffectType.BREATHE, breathe);
                data.getEffects().put(EffectType.GRADIENT_WAVE, wave);
                data.getEffects().put(EffectType.PARTICLES, particles);
            }
            case "alert" -> {
                EffectConfig pulse = new EffectConfig(EffectType.PULSE);
                pulse.setSpeed(4.5);
                pulse.setAmplitude(0.15);
                EffectConfig shake = new EffectConfig(EffectType.SHAKE);
                shake.setSpeed(14.0);
                shake.setAmplitude(0.035);
                data.getEffects().put(EffectType.PULSE, pulse);
                data.getEffects().put(EffectType.SHAKE, shake);
            }
            case "clean" -> {
                // Efeitos ja limpos
            }
            default -> {
                return false;
            }
        }
        updateAndSave(data);
        return true;
    }

    public void updateAndSave(HologramData data) {
        spawnOrUpdate(data);
        save();
    }

    public void spawnAll() {
        for (HologramData data : holograms.values()) {
            if (data.isEnabled()) {
                spawnOrUpdate(data);
            }
        }
    }

    public void despawnAll() {
        for (UUID uuid : new ArrayList<>(spawnedEntities.values())) {
            Entity entity = Bukkit.getEntity(uuid);
            if (entity != null && entity.isValid()) {
                entity.remove();
            }
        }
        spawnedEntities.clear();
    }

    public void despawn(String id) {
        UUID uuid = spawnedEntities.remove(id.toLowerCase(Locale.ROOT));
        if (uuid != null) {
            Entity entity = Bukkit.getEntity(uuid);
            if (entity != null && entity.isValid()) {
                entity.remove();
            }
        }
    }

    public void spawnOrUpdate(HologramData data) {
        String key = data.getId().toLowerCase(Locale.ROOT);
        if (!data.isEnabled()) {
            despawn(data.getId());
            return;
        }

        Location loc = data.toLocation();
        if (loc == null || loc.getWorld() == null) {
            return;
        }
        if (!loc.getWorld().isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
            return;
        }

        TextDisplay existing = getSpawnedEntity(data.getId());
        if (existing != null) {
            if (!existing.getWorld().equals(loc.getWorld())) {
                existing.remove();
                spawnedEntities.remove(key);
            } else {
                existing.teleport(loc);
                applyBaseProperties(existing, data);
                return;
            }
        }

        TextDisplay spawned = loc.getWorld().spawn(loc, TextDisplay.class, td -> {
            td.setPersistent(false);
            applyBaseProperties(td, data);
        });
        spawnedEntities.put(key, spawned.getUniqueId());
    }

    public void applyBaseProperties(TextDisplay td, HologramData data) {
        td.getPersistentDataContainer().set(hologramIdKey, PersistentDataType.STRING, data.getId());
        td.setBillboard(resolveEffectiveBillboard(data));
        td.setAlignment(data.getAlignment());
        td.setShadowed(data.isShadowed());
        td.setSeeThrough(data.isSeeThrough());
        td.setLineWidth(data.getLineWidth());
        td.setViewRange(data.getViewRange());
        td.setInterpolationDuration(data.getInterpolationTicks());
        td.setInterpolationDelay(0);

        if (data.getOpacity() >= 0) {
            td.setTextOpacity((byte) data.getOpacity());
        } else {
            td.setTextOpacity((byte) -1);
        }

        applyBackground(td, data.getBackground());

        if (!data.hasAnyTransformEffect()) {
            td.setTransformation(new Transformation(
                new Vector3f(0f, 0f, 0f),
                new Quaternionf(),
                new Vector3f(data.getScaleX(), data.getScaleY(), data.getScaleZ()),
                new Quaternionf()
            ));
        }

        if (!data.hasAnyDynamicTextEffect()) {
            td.text(TextUtil.parse(buildJoinedLines(data, 0.0)));
        }
    }

    public Display.Billboard resolveEffectiveBillboard(HologramData data) {
        EffectConfig spin = data.getEffect(EffectType.SPIN);
        if (spin != null && spin.isEnabled() && !spin.getAxis().equals("Z")) {
            // Para giro 360 graus no eixo Y ou X ser visivel, FIXED evita o cliente sobrescrever o yaw
            return Display.Billboard.FIXED;
        }
        return data.getBillboard();
    }

    public String buildJoinedLines(HologramData data, double phase) {
        Map<String, String> placeholders = Map.of(
            "{online}", String.valueOf(Bukkit.getOnlinePlayers().size()),
            "{max_players}", String.valueOf(Bukkit.getMaxPlayers()),
            "{world}", data.getWorldName(),
            "{time}", LocalTime.now().format(TIME_FMT),
            "{phase}", String.format(Locale.US, "%.2f", phase)
        );
        StringBuilder sb = new StringBuilder();
        List<String> lines = data.getLines();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            String line = lines.get(i);
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                line = line.replace(entry.getKey(), entry.getValue());
            }
            sb.append(line);
        }
        return sb.toString();
    }

    private void applyBackground(TextDisplay td, String rawBg) {
        if (rawBg == null || rawBg.equalsIgnoreCase("transparent") || rawBg.equalsIgnoreCase("none")) {
            td.setDefaultBackground(false);
            td.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            return;
        }
        if (rawBg.equalsIgnoreCase("default")) {
            td.setDefaultBackground(true);
            return;
        }
        td.setDefaultBackground(false);
        td.setBackgroundColor(parseArgbColor(rawBg));
    }

    public static Color parseArgbColor(String hex) {
        String clean = hex.trim();
        if (clean.startsWith("#")) {
            clean = clean.substring(1);
        }
        try {
            if (clean.length() == 8) {
                long val = Long.parseLong(clean, 16);
                int a = (int) ((val >> 24) & 0xFF);
                int r = (int) ((val >> 16) & 0xFF);
                int g = (int) ((val >> 8) & 0xFF);
                int b = (int) (val & 0xFF);
                return Color.fromARGB(a, r, g, b);
            }
            if (clean.length() == 6) {
                int rgb = Integer.parseInt(clean, 16);
                return Color.fromARGB(160, (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
            }
        } catch (NumberFormatException ignored) {
            // fallback abaixo
        }
        return Color.fromARGB(0, 0, 0, 0);
    }

    public void syncChunk(Chunk chunk) {
        for (Entity entity : chunk.getEntities()) {
            if (entity instanceof TextDisplay td) {
                String tag = td.getPersistentDataContainer().get(hologramIdKey, PersistentDataType.STRING);
                if (tag != null) {
                    UUID tracked = spawnedEntities.get(tag.toLowerCase(Locale.ROOT));
                    if (tracked == null || !tracked.equals(td.getUniqueId())) {
                        td.remove();
                    }
                }
            }
        }

        World chunkWorld = chunk.getWorld();
        int cx = chunk.getX();
        int cz = chunk.getZ();

        for (HologramData data : holograms.values()) {
            if (!data.isEnabled() || !data.getWorldName().equalsIgnoreCase(chunkWorld.getName())) {
                continue;
            }
            int hx = ((int) Math.floor(data.getX())) >> 4;
            int hz = ((int) Math.floor(data.getZ())) >> 4;
            if (hx == cx && hz == cz) {
                spawnOrUpdate(data);
            }
        }
    }

    public void syncWorld(World world) {
        for (Chunk chunk : world.getLoadedChunks()) {
            syncChunk(chunk);
        }
    }

    private void cleanupOrphanEntitiesInLoadedWorlds() {
        for (World world : Bukkit.getWorlds()) {
            for (TextDisplay td : world.getEntitiesByClass(TextDisplay.class)) {
                if (td.getPersistentDataContainer().has(hologramIdKey, PersistentDataType.STRING)) {
                    td.remove();
                }
            }
        }
    }
}
