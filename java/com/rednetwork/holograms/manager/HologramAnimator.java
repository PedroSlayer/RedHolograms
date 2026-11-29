package com.rednetwork.holograms.manager;

import com.rednetwork.holograms.RedHologramsPlugin;
import com.rednetwork.holograms.model.EffectConfig;
import com.rednetwork.holograms.model.EffectType;
import com.rednetwork.holograms.model.HologramData;
import com.rednetwork.holograms.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;

public class HologramAnimator {

    private final RedHologramsPlugin plugin;
    private final HologramManager manager;
    private BukkitTask task;
    private long elapsedTicks = 0L;

    public HologramAnimator(RedHologramsPlugin plugin, HologramManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    public void start() {
        stop();
        long interval = Math.max(1L, plugin.getConfig().getLong("settings.animation-tick-interval", 2L));
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> tick(interval), interval, interval);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void tick(long intervalTicks) {
        elapsedTicks += intervalTicks;
        if (Bukkit.getOnlinePlayers().isEmpty()) {
            return;
        }

        double seconds = elapsedTicks / 20.0;
        double maxParticleDist = plugin.getConfig().getDouble("settings.particle-view-distance", 40.0);
        double maxParticleDistSq = maxParticleDist * maxParticleDist;

        for (HologramData data : manager.getAll()) {
            if (!data.isEnabled()) {
                continue;
            }
            TextDisplay td = manager.getSpawnedEntity(data.getId());
            if (td == null) {
                continue;
            }

            if (data.hasAnyTransformEffect()) {
                applyTransformEffects(td, data, seconds, (int) intervalTicks);
            }

            if (data.hasAnyDynamicTextEffect()) {
                applyDynamicText(td, data, seconds);
            }

            EffectConfig particles = data.getEffect(EffectType.PARTICLES);
            if (particles != null && particles.isEnabled()) {
                spawnOrbitParticles(data, particles, seconds, maxParticleDistSq);
            }
        }
    }

    private void applyTransformEffects(TextDisplay td, HologramData data, double seconds, int intervalTicks) {
        float tx = 0f;
        float ty = 0f;
        float tz = 0f;

        float sx = data.getScaleX();
        float sy = data.getScaleY();
        float sz = data.getScaleZ();

        Quaternionf leftRot = new Quaternionf();
        Quaternionf rightRot = new Quaternionf();

        // 1. PULSE: aumenta e diminui suavemente
        EffectConfig pulse = data.getEffect(EffectType.PULSE);
        if (pulse != null && pulse.isEnabled()) {
            float factor = 1.0f + (float) (pulse.getAmplitude() * Math.sin(seconds * pulse.getSpeed()));
            factor = Math.max(0.15f, factor);
            sx *= factor;
            sy *= factor;
            sz *= factor;
        }

        // 2. BREATHE: batimento duplo organico
        EffectConfig breathe = data.getEffect(EffectType.BREATHE);
        if (breathe != null && breathe.isEnabled()) {
            double cycle = (seconds * breathe.getSpeed()) % (Math.PI * 2.0);
            double beat1 = Math.pow(Math.max(0.0, Math.sin(cycle)), 4.0);
            double beat2 = 0.55 * Math.pow(Math.max(0.0, Math.sin(cycle - 0.85)), 6.0);
            float factor = 1.0f + (float) (breathe.getAmplitude() * (beat1 + beat2));
            sx *= factor;
            sy *= factor;
            sz *= factor;
        }

        // 3. FLOAT: sobe e desce suavemente
        EffectConfig flt = data.getEffect(EffectType.FLOAT);
        if (flt != null && flt.isEnabled()) {
            ty += (float) (flt.getAmplitude() * Math.sin(seconds * flt.getSpeed()));
        }

        // 4. BOUNCE: quique elastico com leve squash-and-stretch
        EffectConfig bounce = data.getEffect(EffectType.BOUNCE);
        if (bounce != null && bounce.isEnabled()) {
            double wave = Math.abs(Math.sin(seconds * bounce.getSpeed()));
            ty += (float) (bounce.getAmplitude() * wave);
            float stretchY = (float) (0.90 + 0.22 * wave);
            float squashXZ = (float) (1.06 - 0.12 * wave);
            sx *= squashXZ;
            sy *= stretchY;
            sz *= squashXZ;
        }

        // 5. SHAKE: vibracao rapida
        EffectConfig shake = data.getEffect(EffectType.SHAKE);
        if (shake != null && shake.isEnabled()) {
            double spd = shake.getSpeed();
            double amp = shake.getAmplitude();
            tx += (float) (amp * Math.sin(seconds * spd * 1.7));
            ty += (float) (amp * Math.cos(seconds * spd * 2.3));
        }

        // 6. ORBIT: orbita horizontal em X/Z
        EffectConfig orbit = data.getEffect(EffectType.ORBIT);
        if (orbit != null && orbit.isEnabled()) {
            double angle = seconds * orbit.getSpeed();
            tx += (float) (orbit.getAmplitude() * Math.cos(angle));
            tz += (float) (orbit.getAmplitude() * Math.sin(angle));
        }

        // 7. SPIN: rotacao continua 360 graus (eixo Y, X ou Z)
        EffectConfig spin = data.getEffect(EffectType.SPIN);
        if (spin != null && spin.isEnabled()) {
            float angle = (float) ((seconds * spin.getSpeed()) % (Math.PI * 2.0));
            switch (spin.getAxis()) {
                case "X" -> leftRot.rotateX(angle);
                case "Z" -> leftRot.rotateZ(angle);
                default -> leftRot.rotateY(angle);
            }
        }

        // 8. SWAY: balanco em pendulo lateral
        EffectConfig sway = data.getEffect(EffectType.SWAY);
        if (sway != null && sway.isEnabled()) {
            float tilt = (float) (sway.getAmplitude() * Math.sin(seconds * sway.getSpeed()));
            leftRot.rotateZ(tilt);
        }

        int interp = Math.max(intervalTicks, data.getInterpolationTicks());
        td.setInterpolationDelay(0);
        td.setInterpolationDuration(interp);
        td.setTransformation(new Transformation(
            new Vector3f(tx, ty, tz),
            leftRot,
            new Vector3f(sx, sy, sz),
            rightRot
        ));
    }

    private void applyDynamicText(TextDisplay td, HologramData data, double seconds) {
        double phase = Math.sin(seconds * 1.8);
        String joined = manager.buildJoinedLines(data, phase);

        EffectConfig typewriter = data.getEffect(EffectType.TYPEWRITER);
        if (typewriter != null && typewriter.isEnabled()) {
            joined = applyTypewriter(joined, seconds, typewriter.getSpeed());
        }

        EffectConfig rainbow = data.getEffect(EffectType.RAINBOW);
        EffectConfig gradWave = data.getEffect(EffectType.GRADIENT_WAVE);

        if (rainbow != null && rainbow.isEnabled()) {
            int rainbowPhase = (int) Math.floor((seconds * rainbow.getSpeed() * 10.0) % 360.0);
            joined = wrapEachLine(joined, "<rainbow:" + rainbowPhase + ">", "</rainbow>");
        } else if (gradWave != null && gradWave.isEnabled()) {
            double gradPhase = ((seconds * gradWave.getSpeed()) % 2.0) - 1.0;
            String pStr = String.format(Locale.US, "%.2f", gradPhase);
            joined = wrapEachLine(
                joined,
                "<gradient:" + gradWave.getColor1() + ":" + gradWave.getColor2() + ":" + pStr + ">",
                "</gradient>"
            );
        }

        td.text(TextUtil.parse(joined));
    }

    private String wrapEachLine(String joined, String openTag, String closeTag) {
        String[] lines = joined.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                sb.append('\n');
            }
            if (!lines[i].isBlank()) {
                sb.append(openTag).append(lines[i]).append(closeTag);
            }
        }
        return sb.toString();
    }

    /**
     * Revela caracteres visiveis preservando todas as tags MiniMessage intactas para nunca quebrar a formatacao.
     */
    private String applyTypewriter(String text, double seconds, double charsPerSecond) {
        int visibleTotal = countVisibleChars(text);
        if (visibleTotal <= 0) {
            return text;
        }
        int pauseTicks = 12;
        int cycleLength = visibleTotal + pauseTicks;
        int visibleLimit = (int) Math.floor((seconds * charsPerSecond) % cycleLength) + 1;
        if (visibleLimit >= visibleTotal) {
            return text;
        }

        StringBuilder out = new StringBuilder(text.length());
        int shown = 0;
        boolean insideTag = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '<') {
                insideTag = true;
                out.append(c);
            } else if (c == '>') {
                insideTag = false;
                out.append(c);
            } else if (insideTag) {
                out.append(c);
            } else if (c == '\n') {
                out.append(c);
            } else if (shown < visibleLimit) {
                out.append(c);
                shown++;
            }
        }
        return out.toString();
    }

    private int countVisibleChars(String text) {
        int count = 0;
        boolean insideTag = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '<') {
                insideTag = true;
            } else if (c == '>') {
                insideTag = false;
            } else if (!insideTag && c != '\n') {
                count++;
            }
        }
        return count;
    }

    private void spawnOrbitParticles(HologramData data, EffectConfig cfg, double seconds, double maxDistSq) {
        Location base = data.toLocation();
        if (base == null || base.getWorld() == null) {
            return;
        }
        World world = base.getWorld();
        List<Player> players = world.getPlayers();
        if (players.isEmpty()) {
            return;
        }

        Particle particle = parseParticle(cfg.getParticle());
        Particle.DustOptions dust = particle == Particle.DUST
            ? new Particle.DustOptions(parseHexRgb(cfg.getColor1()), 0.85f)
            : null;

        double radius = cfg.getRadius();
        double angle1 = seconds * cfg.getSpeed();
        double angle2 = angle1 + Math.PI;
        double yOffset = 0.25 + 0.18 * Math.sin(seconds * cfg.getSpeed() * 1.5);

        double x1 = base.getX() + Math.cos(angle1) * radius;
        double y1 = base.getY() + yOffset;
        double z1 = base.getZ() + Math.sin(angle1) * radius;

        double x2 = base.getX() + Math.cos(angle2) * radius;
        double y2 = base.getY() + 0.5 - yOffset;
        double z2 = base.getZ() + Math.sin(angle2) * radius;

        for (Player viewer : players) {
            if (viewer.getLocation().distanceSquared(base) > maxDistSq) {
                continue;
            }
            if (dust != null) {
                viewer.spawnParticle(Particle.DUST, x1, y1, z1, 1, 0, 0, 0, 0, dust);
                viewer.spawnParticle(Particle.DUST, x2, y2, z2, 1, 0, 0, 0, 0, dust);
            } else {
                viewer.spawnParticle(particle, x1, y1, z1, 1, 0, 0, 0, 0);
                viewer.spawnParticle(particle, x2, y2, z2, 1, 0, 0, 0, 0);
            }
        }
    }

    private Particle parseParticle(String raw) {
        if (raw == null || raw.isBlank()) {
            return Particle.END_ROD;
        }
        try {
            return Particle.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Particle.END_ROD;
        }
    }

    private Color parseHexRgb(String hex) {
        if (hex == null) {
            return Color.fromRGB(0x00BAD1);
        }
        String clean = hex.trim();
        if (clean.startsWith("#")) {
            clean = clean.substring(1);
        }
        try {
            return Color.fromRGB(Integer.parseInt(clean, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return Color.fromRGB(0x00BAD1);
        }
    }
}
