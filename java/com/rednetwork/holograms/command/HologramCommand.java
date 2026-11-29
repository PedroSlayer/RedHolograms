package com.rednetwork.holograms.command;

import com.rednetwork.holograms.RedHologramsPlugin;
import com.rednetwork.holograms.gui.HologramGuiManager;
import com.rednetwork.holograms.manager.HologramManager;
import com.rednetwork.holograms.model.EffectConfig;
import com.rednetwork.holograms.model.EffectType;
import com.rednetwork.holograms.model.HologramData;
import com.rednetwork.holograms.storage.HologramStorage;
import com.rednetwork.holograms.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class HologramCommand implements TabExecutor {

    private static final List<String> SUBCOMMANDS = List.of(
        "create", "delete", "clone", "list", "info", "tp",
        "movehere", "pos", "offset",
        "addline", "setline", "insertline", "removeline", "lines",
        "scale", "set", "effect", "preset", "gui", "reload"
    );

    private static final List<String> PROPERTIES = List.of(
        "enabled", "billboard", "alignment", "background", "shadow",
        "see-through", "line-width", "view-range", "opacity", "yaw", "pitch", "interpolation"
    );

    private static final List<String> EFFECT_OPS = List.of("add", "remove", "clear", "list", "config");
    private static final List<String> EFFECT_PARAMS = List.of(
        "enabled", "speed", "amplitude", "axis", "color1", "color2", "particle", "radius"
    );
    private static final List<String> PARTICLES = List.of(
        "END_ROD", "DUST", "FLAME", "SOUL_FIRE_FLAME", "ENCHANT", "HEART", "CHERRY_LEAVES", "GLOW", "ELECTRIC_SPARK"
    );

    private final RedHologramsPlugin plugin;
    private final HologramManager manager;
    private final HologramGuiManager guiManager;

    public HologramCommand(RedHologramsPlugin plugin, HologramManager manager, HologramGuiManager guiManager) {
        this.plugin = plugin;
        this.manager = manager;
        this.guiManager = guiManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("redholograms.admin")) {
            sender.sendMessage(TextUtil.parse(plugin.getConfig().getString(
                "messages.no-permission",
                "<#E22C27>Você não tem permissão para usar este comando.</#E22C27>"
            )));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender, label);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "create" -> handleCreate(sender, label, args);
            case "delete", "remove" -> handleDelete(sender, label, args);
            case "clone" -> handleClone(sender, label, args);
            case "list" -> handleList(sender, label);
            case "info" -> handleInfo(sender, label, args);
            case "tp", "teleport" -> handleTp(sender, label, args);
            case "movehere" -> handleMoveHere(sender, label, args);
            case "pos" -> handlePos(sender, label, args);
            case "offset" -> handleOffset(sender, label, args);
            case "addline" -> handleAddLine(sender, label, args);
            case "setline" -> handleSetLine(sender, label, args);
            case "insertline" -> handleInsertLine(sender, label, args);
            case "removeline" -> handleRemoveLine(sender, label, args);
            case "lines" -> handleLines(sender, label, args);
            case "scale" -> handleScale(sender, label, args);
            case "set" -> handleSet(sender, label, args);
            case "effect", "effects" -> handleEffect(sender, label, args);
            case "preset" -> handlePreset(sender, label, args);
            case "gui", "menu" -> handleGui(sender);
            case "reload" -> {
                plugin.reloadPlugin();
                sender.sendMessage(TextUtil.parse(plugin.getConfig().getString(
                    "messages.reloaded",
                    "<#2DCA70>Configuração e hologramas do RedHolograms recarregados!</#2DCA70>"
                )));
            }
            default -> sendHelp(sender, label);
        }
        return true;
    }

    private void handleCreate(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Apenas jogadores podem criar hologramas nesta posição.</#E22C27>"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " create <id> [texto inicial...]</#FFFFFF>"));
            return;
        }
        String id = args[1].trim();
        if (!id.matches("[A-Za-z0-9_-]{1,32}")) {
            sender.sendMessage(TextUtil.parse("<#E22C27>ID inválido! Use apenas letras, números, '_' e '-' (até 32 caracteres).</#E22C27>"));
            return;
        }
        if (manager.exists(id)) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Já existe um holograma com o ID '<#FFFFFF>" + id + "</#FFFFFF>'.</#E22C27>"));
            return;
        }

        List<String> lines = new ArrayList<>();
        if (args.length >= 3) {
            String raw = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
            for (String part : raw.split("\\\\n")) {
                lines.add(part);
            }
        }

        Location loc = player.getLocation().clone().add(0, 1.4, 0);
        HologramData created = manager.create(id, loc, lines);
        if (created == null) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Não foi possível criar o holograma.</#E22C27>"));
            return;
        }

        sender.sendMessage(TextUtil.parse(
            "<#2DCA70>Holograma <#FFFFFF>" + created.getId() + "</#FFFFFF> criado com sucesso!</#2DCA70>"
        ));
        sender.sendMessage(TextUtil.parse(
            "<#828A92>Adicione efeitos com <#9958F3><click:suggest_command:'/" + label + " effect " + created.getId()
            + " add '>/" + label + " effect " + created.getId() + " add <efeito></click></#9958F3> ou presets com "
            + "<#FCD04F><click:suggest_command:'/" + label + " preset " + created.getId()
            + " '>/" + label + " preset " + created.getId() + " <preset></click></#FCD04F>.</#828A92>"
        ));
    }

    private void handleDelete(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " delete <id></#FFFFFF>"));
            return;
        }
        if (!manager.delete(args[1])) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Holograma '<#FFFFFF>" + args[1] + "</#FFFFFF>' não encontrado.</#E22C27>"));
            return;
        }
        sender.sendMessage(TextUtil.parse("<#2DCA70>Holograma <#FFFFFF>" + args[1] + "</#FFFFFF> removido!</#2DCA70>"));
    }

    private void handleClone(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Apenas jogadores podem clonar hologramas.</#E22C27>"));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " clone <idOrigem> <novoId></#FFFFFF>"));
            return;
        }
        if (!manager.exists(args[1])) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Holograma '<#FFFFFF>" + args[1] + "</#FFFFFF>' não encontrado.</#E22C27>"));
            return;
        }
        if (!args[2].matches("[A-Za-z0-9_-]{1,32}")) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Novo ID inválido!</#E22C27>"));
            return;
        }
        if (manager.exists(args[2])) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Já existe um holograma com o ID '<#FFFFFF>" + args[2] + "</#FFFFFF>'.</#E22C27>"));
            return;
        }
        HologramData copy = manager.cloneHologram(args[1], args[2], player.getLocation().clone().add(0, 1.4, 0));
        sender.sendMessage(TextUtil.parse(
            "<#2DCA70>Holograma <#FFFFFF>" + copy.getId() + "</#FFFFFF> clonado de <#FCD04F>" + args[1] + "</#FCD04F>!</#2DCA70>"
        ));
    }

    private void handleList(CommandSender sender, String label) {
        if (manager.getAll().isEmpty()) {
            sender.sendMessage(TextUtil.parse("<#F9772B>Nenhum holograma criado ainda. Use <#FFFFFF>/" + label + " create <id></#FFFFFF>.</#F9772B>"));
            return;
        }
        sender.sendMessage(TextUtil.parse(""));
        sender.sendMessage(TextUtil.parse("<gradient:#9958F3:#AF7DF5><bold>RedHolograms — Hologramas (" + manager.getAll().size() + ")</bold></gradient>"));
        for (HologramData data : manager.getAll()) {
            String badge = data.isEnabled() ? "<#2DCA70>[ᴀᴛɪᴠᴏ]</#2DCA70>" : "<#E22C27>[ɪɴᴀᴛɪᴠᴏ]</#E22C27>";
            sender.sendMessage(TextUtil.parse(
                " " + badge + " <#FFFFFF>" + data.getId() + "</#FFFFFF> <#828A92>(" + data.getWorldName() + " "
                + formatCoords(data) + " | " + data.getEffects().size() + " efeitos)</#828A92> "
                + "<#00BAD1><click:run_command:'/" + label + " tp " + data.getId() + "'><hover:show_text:'<#2DCA70>Teleportar</#2DCA70>'>[ᴛᴘ]</hover></click></#00BAD1> "
                + "<#FCD04F><click:run_command:'/" + label + " info " + data.getId() + "'><hover:show_text:'<#FCD04F>Ver detalhes</#FCD04F>'>[ɪɴꜰᴏ]</hover></click></#FCD04F>"
            ));
        }
        sender.sendMessage(TextUtil.parse(""));
    }

    private void handleInfo(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " info <id></#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data != null) {
            sendInfo(sender, data);
        }
    }

    public void sendInfo(CommandSender sender, HologramData data) {
        sender.sendMessage(TextUtil.parse(""));
        sender.sendMessage(TextUtil.parse("<gradient:#9958F3:#AF7DF5><bold>RedHolograms — " + data.getId() + "</bold></gradient>"));
        sender.sendMessage(TextUtil.parse(" <#C9CFD4>Estado:</#C9CFD4> " + (data.isEnabled() ? "<#2DCA70>ᴀᴛɪᴠᴏ</#2DCA70>" : "<#E22C27>ɪɴᴀᴛɪᴠᴏ</#E22C27>")));
        sender.sendMessage(TextUtil.parse(" <#C9CFD4>Localização:</#C9CFD4> <#FFFFFF>" + data.getWorldName() + "</#FFFFFF> <#828A92>(" + formatCoords(data) + ")</#828A92>"));
        sender.sendMessage(TextUtil.parse(" <#C9CFD4>Escala:</#C9CFD4> <#FCD04F>" + data.getScaleX() + ", " + data.getScaleY() + ", " + data.getScaleZ() + "</#FCD04F> <#828A92>|</#828A92> <#C9CFD4>Billboard:</#C9CFD4> <#FFFFFF>" + data.getBillboard().name() + "</#FFFFFF>"));
        sender.sendMessage(TextUtil.parse(" <#C9CFD4>Alinhamento:</#C9CFD4> <#FFFFFF>" + data.getAlignment().name() + "</#FFFFFF> <#828A92>|</#828A92> <#C9CFD4>Fundo:</#C9CFD4> <#FFFFFF>" + data.getBackground() + "</#FFFFFF> <#828A92>|</#828A92> <#C9CFD4>Sombra:</#C9CFD4> <#FFFFFF>" + data.isShadowed() + "</#FFFFFF>"));

        sender.sendMessage(TextUtil.parse(" <#C9CFD4>Linhas (" + data.getLines().size() + "):</#C9CFD4>"));
        for (int i = 0; i < data.getLines().size(); i++) {
            sender.sendMessage(TextUtil.parse(
                "  <#828A92>" + (i + 1) + ".</#828A92> " + data.getLines().get(i)
            ));
        }

        sender.sendMessage(TextUtil.parse(" <#C9CFD4>Efeitos ativos (" + data.getEffects().size() + "):</#C9CFD4>"));
        if (data.getEffects().isEmpty()) {
            sender.sendMessage(TextUtil.parse("  <#828A92>Nenhum efeito configurado.</#828A92>"));
        } else {
            for (EffectConfig cfg : data.getEffects().values()) {
                String state = cfg.isEnabled() ? "<#2DCA70>[ᴏɴ]</#2DCA70>" : "<#E22C27>[ᴏꜰꜰ]</#E22C27>";
                sender.sendMessage(TextUtil.parse(
                    "  " + state + " <#FCD04F>" + cfg.getType().getKey() + "</#FCD04F> "
                    + "<#828A92>(vel: " + cfg.getSpeed() + ", amp: " + cfg.getAmplitude()
                    + (cfg.getType() == EffectType.SPIN ? ", eixo: " + cfg.getAxis() : "")
                    + (cfg.getType() == EffectType.GRADIENT_WAVE ? ", cores: " + cfg.getColor1() + " -> " + cfg.getColor2() : "")
                    + (cfg.getType() == EffectType.PARTICLES ? ", partícula: " + cfg.getParticle() + ", raio: " + cfg.getRadius() : "")
                    + ")</#828A92>"
                ));
            }
        }
        sender.sendMessage(TextUtil.parse(""));
    }

    private void handleTp(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Apenas jogadores podem teleportar.</#E22C27>"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " tp <id></#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        Location loc = data.toLocation();
        if (loc == null) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Mundo '<#FFFFFF>" + data.getWorldName() + "</#FFFFFF>' não está carregado.</#E22C27>"));
            return;
        }
        player.teleport(loc);
        sender.sendMessage(TextUtil.parse("<#2DCA70>Teleportado para <#FFFFFF>" + data.getId() + "</#FFFFFF>!</#2DCA70>"));
    }

    private void handleMoveHere(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Apenas jogadores podem mover hologramas.</#E22C27>"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " movehere <id> [center]</#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        Location loc = player.getLocation().clone().add(0, 1.4, 0);
        if (args.length >= 3 && args[2].equalsIgnoreCase("center")) {
            loc.setX(loc.getBlockX() + 0.5);
            loc.setZ(loc.getBlockZ() + 0.5);
        }
        data.setLocation(loc);
        manager.updateAndSave(data);
        sender.sendMessage(TextUtil.parse(
            "<#2DCA70>Holograma <#FFFFFF>" + data.getId() + "</#FFFFFF> movido para <#FCD04F>" + formatCoords(data) + "</#FCD04F>!"
        ));
    }

    private void handlePos(CommandSender sender, String label, String[] args) {
        if (args.length < 5) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " pos <id> <x> <y> <z> [mundo]</#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        Double x = parseDouble(args[2]);
        Double y = parseDouble(args[3]);
        Double z = parseDouble(args[4]);
        if (x == null || y == null || z == null) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Coordenadas inválidas!</#E22C27>"));
            return;
        }
        if (args.length >= 6) {
            World world = Bukkit.getWorld(args[5]);
            if (world == null) {
                sender.sendMessage(TextUtil.parse("<#E22C27>Mundo '<#FFFFFF>" + args[5] + "</#FFFFFF>' não encontrado.</#E22C27>"));
                return;
            }
            data.setWorldName(world.getName());
        }
        data.setX(x);
        data.setY(y);
        data.setZ(z);
        manager.updateAndSave(data);
        sender.sendMessage(TextUtil.parse("<#2DCA70>Posição de <#FFFFFF>" + data.getId() + "</#FFFFFF> atualizada!</#2DCA70>"));
    }

    private void handleOffset(CommandSender sender, String label, String[] args) {
        if (args.length < 5) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " offset <id> <dx> <dy> <dz></#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        Double dx = parseDouble(args[2]);
        Double dy = parseDouble(args[3]);
        Double dz = parseDouble(args[4]);
        if (dx == null || dy == null || dz == null) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Deslocamento inválido!</#E22C27>"));
            return;
        }
        data.setX(data.getX() + dx);
        data.setY(data.getY() + dy);
        data.setZ(data.getZ() + dz);
        manager.updateAndSave(data);
        sender.sendMessage(TextUtil.parse("<#2DCA70>Holograma <#FFFFFF>" + data.getId() + "</#FFFFFF> deslocado para <#FCD04F>" + formatCoords(data) + "</#FCD04F>!</#2DCA70>"));
    }

    private void handleAddLine(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " addline <id> <texto...></#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        String text = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        if (text.equalsIgnoreCase("empty") || text.equalsIgnoreCase("<empty>")) {
            text = "";
        }
        data.getLines().add(text);
        manager.updateAndSave(data);
        sender.sendMessage(TextUtil.parse("<#2DCA70>Linha #" + data.getLines().size() + " adicionada em <#FFFFFF>" + data.getId() + "</#FFFFFF>!</#2DCA70>"));
    }

    private void handleSetLine(CommandSender sender, String label, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " setline <id> <número> <texto...></#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        Integer idx = parseLineIndex(sender, args[2], data.getLines().size());
        if (idx == null) {
            return;
        }
        String text = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        if (text.equalsIgnoreCase("empty") || text.equalsIgnoreCase("<empty>")) {
            text = "";
        }
        data.getLines().set(idx, text);
        manager.updateAndSave(data);
        sender.sendMessage(TextUtil.parse("<#2DCA70>Linha #" + (idx + 1) + " de <#FFFFFF>" + data.getId() + "</#FFFFFF> atualizada!</#2DCA70>"));
    }

    private void handleInsertLine(CommandSender sender, String label, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " insertline <id> <número> <texto...></#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        int num;
        try {
            num = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Número de linha inválido.</#E22C27>"));
            return;
        }
        int idx = Math.max(0, Math.min(num - 1, data.getLines().size()));
        String text = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        if (text.equalsIgnoreCase("empty") || text.equalsIgnoreCase("<empty>")) {
            text = "";
        }
        data.getLines().add(idx, text);
        manager.updateAndSave(data);
        sender.sendMessage(TextUtil.parse("<#2DCA70>Linha inserida na posição #" + (idx + 1) + " em <#FFFFFF>" + data.getId() + "</#FFFFFF>!</#2DCA70>"));
    }

    private void handleRemoveLine(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " removeline <id> <número></#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        Integer idx = parseLineIndex(sender, args[2], data.getLines().size());
        if (idx == null) {
            return;
        }
        data.getLines().remove((int) idx);
        manager.updateAndSave(data);
        sender.sendMessage(TextUtil.parse("<#2DCA70>Linha #" + (idx + 1) + " removida de <#FFFFFF>" + data.getId() + "</#FFFFFF>!</#2DCA70>"));
    }

    private void handleLines(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " lines <id></#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        sender.sendMessage(TextUtil.parse(""));
        sender.sendMessage(TextUtil.parse("<gradient:#9958F3:#AF7DF5><bold>Linhas — " + data.getId() + "</bold></gradient>"));
        for (int i = 0; i < data.getLines().size(); i++) {
            int num = i + 1;
            String raw = data.getLines().get(i);
            sender.sendMessage(TextUtil.parse(
                " <#828A92>" + num + ".</#828A92> " + (raw.isEmpty() ? "<#828A92>(vazia)</#828A92>" : raw) + " "
                + "<#00BAD1><click:suggest_command:'/" + label + " setline " + data.getId() + " " + num + " " + raw.replace("'", "")
                + "'><hover:show_text:'<#FCD04F>Editar esta linha</#FCD04F>'>[ᴇᴅɪᴛᴀʀ]</hover></click></#00BAD1>"
            ));
        }
        sender.sendMessage(TextUtil.parse(""));
    }

    private void handleScale(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " scale <id> <valor> [y] [z]</#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        Float sx = parseFloat(args[2]);
        if (sx == null || sx <= 0) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Escala inválida (0.1 a 15.0).</#E22C27>"));
            return;
        }
        if (args.length >= 5) {
            Float sy = parseFloat(args[3]);
            Float sz = parseFloat(args[4]);
            if (sy == null || sz == null || sy <= 0 || sz <= 0) {
                sender.sendMessage(TextUtil.parse("<#E22C27>Valores Y/Z inválidos.</#E22C27>"));
                return;
            }
            data.setScale(sx, sy, sz);
        } else {
            data.setScale(sx);
        }
        manager.updateAndSave(data);
        sender.sendMessage(TextUtil.parse(
            "<#2DCA70>Escala de <#FFFFFF>" + data.getId() + "</#FFFFFF> ajustada para <#FCD04F>"
            + data.getScaleX() + ", " + data.getScaleY() + ", " + data.getScaleZ() + "</#FCD04F>!"
        ));
    }

    private void handleSet(CommandSender sender, String label, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(TextUtil.parse(
                "<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " set <id> <propriedade> <valor></#FFFFFF> "
                + "<#828A92>(" + String.join(", ", PROPERTIES) + ")</#828A92>"
            ));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        String prop = args[2].toLowerCase(Locale.ROOT);
        String val = args[3];

        switch (prop) {
            case "enabled" -> {
                Boolean b = parseBool(val);
                if (b == null) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Use true ou false.</#E22C27>"));
                    return;
                }
                data.setEnabled(b);
            }
            case "billboard" -> {
                try {
                    data.setBillboard(Display.Billboard.valueOf(val.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Use: CENTER, VERTICAL, HORIZONTAL ou FIXED.</#E22C27>"));
                    return;
                }
            }
            case "alignment" -> {
                try {
                    data.setAlignment(TextDisplay.TextAlignment.valueOf(val.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Use: CENTER, LEFT ou RIGHT.</#E22C27>"));
                    return;
                }
            }
            case "background" -> data.setBackground(val);
            case "shadow" -> {
                Boolean b = parseBool(val);
                if (b == null) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Use true ou false.</#E22C27>"));
                    return;
                }
                data.setShadowed(b);
            }
            case "see-through" -> {
                Boolean b = parseBool(val);
                if (b == null) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Use true ou false.</#E22C27>"));
                    return;
                }
                data.setSeeThrough(b);
            }
            case "line-width" -> {
                try {
                    data.setLineWidth(Integer.parseInt(val));
                } catch (NumberFormatException e) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Valor inteiro inválido (ex: 240).</#E22C27>"));
                    return;
                }
            }
            case "view-range" -> {
                Float f = parseFloat(val);
                if (f == null) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Valor inválido (ex: 1.0).</#E22C27>"));
                    return;
                }
                data.setViewRange(f);
            }
            case "opacity" -> {
                try {
                    data.setOpacity(Integer.parseInt(val));
                } catch (NumberFormatException e) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Informe de -1 (padrão) até 255.</#E22C27>"));
                    return;
                }
            }
            case "yaw" -> {
                Float f = parseFloat(val);
                if (f == null) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Yaw inválido.</#E22C27>"));
                    return;
                }
                data.setYaw(f);
            }
            case "pitch" -> {
                Float f = parseFloat(val);
                if (f == null) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Pitch inválido.</#E22C27>"));
                    return;
                }
                data.setPitch(f);
            }
            case "interpolation" -> {
                try {
                    data.setInterpolationTicks(Integer.parseInt(val));
                } catch (NumberFormatException e) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Informe os ticks de interpolação (ex: 2 ou 3).</#E22C27>"));
                    return;
                }
            }
            default -> {
                sender.sendMessage(TextUtil.parse("<#E22C27>Propriedade desconhecida: <#FFFFFF>" + prop + "</#FFFFFF></#E22C27>"));
                return;
            }
        }

        manager.updateAndSave(data);
        sender.sendMessage(TextUtil.parse(
            "<#2DCA70>Propriedade <#FFFFFF>" + prop + "</#FFFFFF> de <#FCD04F>" + data.getId()
            + "</#FCD04F> definida para <#FFFFFF>" + val + "</#FFFFFF>!"
        ));
    }

    private void handleEffect(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " effect <id> <add|remove|clear|list|config> ...</#FFFFFF>"));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }

        String op = args[2].toLowerCase(Locale.ROOT);
        switch (op) {
            case "add" -> {
                if (args.length < 4) {
                    sender.sendMessage(TextUtil.parse(
                        "<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " effect " + data.getId()
                        + " add <efeito> [velocidade] [amplitude]</#FFFFFF> <#828A92>("
                        + String.join(", ", EffectType.allKeys()) + ")</#828A92>"
                    ));
                    return;
                }
                EffectType type = EffectType.parse(args[3]);
                if (type == null) {
                    sender.sendMessage(TextUtil.parse(
                        "<#E22C27>Efeito inválido! Disponíveis: <#FFFFFF>" + String.join(", ", EffectType.allKeys()) + "</#FFFFFF></#E22C27>"
                    ));
                    return;
                }
                EffectConfig cfg = data.getEffects().computeIfAbsent(type, EffectConfig::new);
                cfg.setEnabled(true);
                if (args.length >= 5) {
                    Double spd = parseDouble(args[4]);
                    if (spd != null) {
                        cfg.setSpeed(spd);
                    }
                }
                if (args.length >= 6) {
                    Double amp = parseDouble(args[5]);
                    if (amp != null) {
                        cfg.setAmplitude(amp);
                    }
                }
                manager.updateAndSave(data);
                sender.sendMessage(TextUtil.parse(
                    "<#2DCA70>Efeito <#FCD04F>" + type.getKey() + "</#FCD04F> ativado em <#FFFFFF>" + data.getId()
                    + "</#FFFFFF> <#828A92>(vel: " + cfg.getSpeed() + ", amp: " + cfg.getAmplitude() + ")</#828A92>!"
                ));
            }
            case "remove" -> {
                if (args.length < 4) {
                    sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " effect " + data.getId() + " remove <efeito></#FFFFFF>"));
                    return;
                }
                EffectType type = EffectType.parse(args[3]);
                if (type == null || data.getEffects().remove(type) == null) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Efeito '<#FFFFFF>" + args[3] + "</#FFFFFF>' não está ativo neste holograma.</#E22C27>"));
                    return;
                }
                manager.updateAndSave(data);
                sender.sendMessage(TextUtil.parse("<#2DCA70>Efeito <#FCD04F>" + type.getKey() + "</#FCD04F> removido de <#FFFFFF>" + data.getId() + "</#FFFFFF>!</#2DCA70>"));
            }
            case "clear" -> {
                data.getEffects().clear();
                manager.updateAndSave(data);
                sender.sendMessage(TextUtil.parse("<#2DCA70>Todos os efeitos de <#FFFFFF>" + data.getId() + "</#FFFFFF> foram removidos!</#2DCA70>"));
            }
            case "list" -> {
                sender.sendMessage(TextUtil.parse("<gradient:#9958F3:#AF7DF5><bold>Efeitos disponíveis:</bold></gradient>"));
                for (EffectType t : EffectType.values()) {
                    boolean on = data.hasActiveEffect(t);
                    sender.sendMessage(TextUtil.parse(
                        " " + (on ? "<#2DCA70>[ᴀᴛɪᴠᴏ]</#2DCA70>" : "<#828A92>[ᴏꜰꜰ]</#828A92>")
                        + " <#FCD04F>" + t.getKey() + "</#FCD04F> <#C9CFD4>— " + t.getDescription() + "</#C9CFD4>"
                    ));
                }
            }
            case "config" -> {
                if (args.length < 6) {
                    sender.sendMessage(TextUtil.parse(
                        "<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " effect " + data.getId()
                        + " config <efeito> <parâmetro> <valor></#FFFFFF> <#828A92>(" + String.join(", ", EFFECT_PARAMS) + ")</#828A92>"
                    ));
                    return;
                }
                EffectType type = EffectType.parse(args[3]);
                if (type == null) {
                    sender.sendMessage(TextUtil.parse("<#E22C27>Efeito inválido!</#E22C27>"));
                    return;
                }
                EffectConfig cfg = data.getEffects().computeIfAbsent(type, EffectConfig::new);
                String param = args[4].toLowerCase(Locale.ROOT);
                String val = args[5];
                switch (param) {
                    case "enabled" -> {
                        Boolean b = parseBool(val);
                        if (b == null) {
                            sender.sendMessage(TextUtil.parse("<#E22C27>Use true ou false.</#E22C27>"));
                            return;
                        }
                        cfg.setEnabled(b);
                    }
                    case "speed" -> {
                        Double d = parseDouble(val);
                        if (d == null) {
                            sender.sendMessage(TextUtil.parse("<#E22C27>Velocidade inválida.</#E22C27>"));
                            return;
                        }
                        cfg.setSpeed(d);
                    }
                    case "amplitude" -> {
                        Double d = parseDouble(val);
                        if (d == null) {
                            sender.sendMessage(TextUtil.parse("<#E22C27>Amplitude inválida.</#E22C27>"));
                            return;
                        }
                        cfg.setAmplitude(d);
                    }
                    case "axis" -> cfg.setAxis(val);
                    case "color1" -> cfg.setColor1(val);
                    case "color2" -> cfg.setColor2(val);
                    case "particle" -> cfg.setParticle(val);
                    case "radius" -> {
                        Double d = parseDouble(val);
                        if (d == null) {
                            sender.sendMessage(TextUtil.parse("<#E22C27>Raio inválido.</#E22C27>"));
                            return;
                        }
                        cfg.setRadius(d);
                    }
                    default -> {
                        sender.sendMessage(TextUtil.parse("<#E22C27>Parâmetro desconhecido: <#FFFFFF>" + param + "</#FFFFFF></#E22C27>"));
                        return;
                    }
                }
                manager.updateAndSave(data);
                sender.sendMessage(TextUtil.parse(
                    "<#2DCA70>Efeito <#FCD04F>" + type.getKey() + "</#FCD04F> (<#FFFFFF>" + param + "</#FFFFFF> = <#FFFFFF>" + val
                    + "</#FFFFFF>) atualizado em <#FFFFFF>" + data.getId() + "</#FFFFFF>!"
                ));
            }
            default -> sender.sendMessage(TextUtil.parse("<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " effect <id> <add|remove|clear|list|config></#FFFFFF>"));
        }
    }

    private void handlePreset(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.parse(
                "<#FCD04F>Use:</#FCD04F> <#FFFFFF>/" + label + " preset <id> <" + String.join("|", HologramManager.PRESETS) + "></#FFFFFF>"
            ));
            return;
        }
        HologramData data = requireHologram(sender, args[1]);
        if (data == null) {
            return;
        }
        if (!manager.applyPreset(data, args[2])) {
            sender.sendMessage(TextUtil.parse(
                "<#E22C27>Preset inválido! Disponíveis: <#FFFFFF>" + String.join(", ", HologramManager.PRESETS) + "</#FFFFFF></#E22C27>"
            ));
            return;
        }
        sender.sendMessage(TextUtil.parse(
            "<#2DCA70>Preset <#FCD04F>" + args[2].toLowerCase(Locale.ROOT) + "</#FCD04F> aplicado em <#FFFFFF>" + data.getId() + "</#FFFFFF>!"
        ));
    }

    private void handleGui(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Apenas jogadores podem abrir a GUI.</#E22C27>"));
            return;
        }
        guiManager.open(player, 0);
    }

    private HologramData requireHologram(CommandSender sender, String id) {
        HologramData data = manager.get(id);
        if (data == null) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Holograma '<#FFFFFF>" + id + "</#FFFFFF>' não encontrado.</#E22C27>"));
        }
        return data;
    }

    private Integer parseLineIndex(CommandSender sender, String raw, int size) {
        int num;
        try {
            num = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Número de linha inválido.</#E22C27>"));
            return null;
        }
        int idx = num - 1;
        if (idx < 0 || idx >= size) {
            sender.sendMessage(TextUtil.parse("<#E22C27>Linha fora do intervalo (1 a " + size + ").</#E22C27>"));
            return null;
        }
        return idx;
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(TextUtil.parse(""));
        sender.sendMessage(TextUtil.parse("<gradient:#9958F3:#AF7DF5><bold>Comandos do RedHolograms</bold></gradient>"));
        sender.sendMessage(TextUtil.parse(" <#FFFFFF>/" + label + " create <id> [texto...]</#FFFFFF> <#828A92>- Cria holograma (use \\n para quebrar linhas)</#828A92>"));
        sender.sendMessage(TextUtil.parse(" <#FFFFFF>/" + label + " addline|setline|insertline|removeline|lines <id> ...</#FFFFFF> <#828A92>- Edita linhas</#828A92>"));
        sender.sendMessage(TextUtil.parse(" <#FFFFFF>/" + label + " effect <id> add|remove|config|list|clear ...</#FFFFFF> <#828A92>- Efeitos animados</#828A92>"));
        sender.sendMessage(TextUtil.parse(" <#FFFFFF>/" + label + " preset <id> <pulse|spin|bouncy|neon|alert|clean></#FFFFFF> <#828A92>- Presets prontos</#828A92>"));
        sender.sendMessage(TextUtil.parse(" <#FFFFFF>/" + label + " scale <id> <escala> [y] [z]</#FFFFFF> <#828A92>- Ajusta tamanho</#828A92>"));
        sender.sendMessage(TextUtil.parse(" <#FFFFFF>/" + label + " set <id> <prop> <valor></#FFFFFF> <#828A92>- Billboard, fundo, sombra, alinhamento...</#828A92>"));
        sender.sendMessage(TextUtil.parse(" <#FFFFFF>/" + label + " movehere|pos|offset|clone <id> ...</#FFFFFF> <#828A92>- Move ou clona</#828A92>"));
        sender.sendMessage(TextUtil.parse(" <#FFFFFF>/" + label + " gui | list | info <id> | tp <id> | delete <id> | reload</#FFFFFF>"));
        sender.sendMessage(TextUtil.parse(""));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("redholograms.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            return filterPrefix(SUBCOMMANDS, args[0]);
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            return switch (sub) {
                case "delete", "remove", "clone", "info", "tp", "teleport",
                     "movehere", "pos", "offset", "addline", "setline", "insertline",
                     "removeline", "lines", "scale", "set", "effect", "effects", "preset" ->
                    filterPrefix(manager.getIds(), args[1]);
                default -> Collections.emptyList();
            };
        }

        if (args.length == 3) {
            return switch (sub) {
                case "movehere" -> filterPrefix(List.of("center"), args[2]);
                case "scale" -> filterPrefix(List.of("0.75", "1.0", "1.5", "2.0", "3.0"), args[2]);
                case "set" -> filterPrefix(PROPERTIES, args[2]);
                case "effect", "effects" -> filterPrefix(EFFECT_OPS, args[2]);
                case "preset" -> filterPrefix(HologramManager.PRESETS, args[2]);
                case "setline", "insertline", "removeline" -> {
                    HologramData data = manager.get(args[1]);
                    if (data == null) {
                        yield Collections.emptyList();
                    }
                    List<String> nums = new ArrayList<>();
                    for (int i = 1; i <= data.getLines().size(); i++) {
                        nums.add(String.valueOf(i));
                    }
                    yield filterPrefix(nums, args[2]);
                }
                case "offset" -> filterPrefix(List.of("0", "0.1", "-0.1", "0.5", "-0.5"), args[2]);
                default -> Collections.emptyList();
            };
        }

        if (args.length == 4) {
            return switch (sub) {
                case "set" -> suggestPropertyValues(args[2], args[3]);
                case "effect", "effects" -> {
                    String op = args[2].toLowerCase(Locale.ROOT);
                    if (op.equals("add") || op.equals("remove") || op.equals("config")) {
                        yield filterPrefix(EffectType.allKeys(), args[3]);
                    }
                    yield Collections.emptyList();
                }
                case "offset" -> filterPrefix(List.of("0", "0.1", "-0.1", "0.5", "-0.5"), args[3]);
                default -> Collections.emptyList();
            };
        }

        if (args.length == 5) {
            if ((sub.equals("effect") || sub.equals("effects"))) {
                if (args[2].equalsIgnoreCase("config")) {
                    return filterPrefix(EFFECT_PARAMS, args[4]);
                }
                if (args[2].equalsIgnoreCase("add")) {
                    return filterPrefix(List.of("1.0", "1.5", "2.0", "3.0", "5.0"), args[4]);
                }
            }
            if (sub.equals("offset")) {
                return filterPrefix(List.of("0", "0.1", "-0.1", "0.5", "-0.5"), args[4]);
            }
        }

        if (args.length == 6) {
            if ((sub.equals("effect") || sub.equals("effects")) && args[2].equalsIgnoreCase("config")) {
                return suggestEffectParamValues(args[4], args[5]);
            }
            if ((sub.equals("effect") || sub.equals("effects")) && args[2].equalsIgnoreCase("add")) {
                return filterPrefix(List.of("0.1", "0.2", "0.35", "0.5"), args[5]);
            }
            if (sub.equals("pos")) {
                return filterPrefix(Bukkit.getWorlds().stream().map(World::getName).toList(), args[5]);
            }
        }

        return Collections.emptyList();
    }

    private List<String> suggestPropertyValues(String prop, String prefix) {
        return switch (prop.toLowerCase(Locale.ROOT)) {
            case "enabled", "shadow", "see-through" -> filterPrefix(List.of("true", "false"), prefix);
            case "billboard" -> filterPrefix(List.of("CENTER", "VERTICAL", "HORIZONTAL", "FIXED"), prefix);
            case "alignment" -> filterPrefix(List.of("CENTER", "LEFT", "RIGHT"), prefix);
            case "background" -> filterPrefix(List.of("transparent", "default", "#80000000", "#AA121418"), prefix);
            case "line-width" -> filterPrefix(List.of("160", "200", "240", "320"), prefix);
            case "view-range" -> filterPrefix(List.of("0.5", "1.0", "1.5", "2.0"), prefix);
            case "opacity" -> filterPrefix(List.of("-1", "255", "200", "150"), prefix);
            case "interpolation" -> filterPrefix(List.of("1", "2", "3", "4", "6"), prefix);
            default -> Collections.emptyList();
        };
    }

    private List<String> suggestEffectParamValues(String param, String prefix) {
        return switch (param.toLowerCase(Locale.ROOT)) {
            case "enabled" -> filterPrefix(List.of("true", "false"), prefix);
            case "axis" -> filterPrefix(List.of("Y", "X", "Z"), prefix);
            case "speed" -> filterPrefix(List.of("0.5", "1.0", "1.5", "2.0", "3.0", "5.0"), prefix);
            case "amplitude" -> filterPrefix(List.of("0.05", "0.15", "0.25", "0.4", "0.8"), prefix);
            case "color1", "color2" -> filterPrefix(List.of("#FC4369", "#FCD04F", "#00BAD1", "#9958F3", "#2DCA70", "#F9772B"), prefix);
            case "particle" -> filterPrefix(PARTICLES, prefix);
            case "radius" -> filterPrefix(List.of("0.6", "0.9", "1.2", "1.6", "2.0"), prefix);
            default -> Collections.emptyList();
        };
    }

    private List<String> filterPrefix(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String opt : options) {
            if (opt.toLowerCase(Locale.ROOT).startsWith(lower)) {
                matches.add(opt);
            }
        }
        return matches;
    }

    private String formatCoords(HologramData d) {
        return String.format(Locale.US, "%.2f, %.2f, %.2f", d.getX(), d.getY(), d.getZ());
    }

    private Float parseFloat(String raw) {
        try {
            return Float.parseFloat(raw.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Double parseDouble(String raw) {
        try {
            return Double.parseDouble(raw.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Boolean parseBool(String raw) {
        if (raw.equalsIgnoreCase("true")) {
            return true;
        }
        if (raw.equalsIgnoreCase("false")) {
            return false;
        }
        return null;
    }
}
