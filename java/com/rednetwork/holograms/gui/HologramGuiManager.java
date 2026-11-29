package com.rednetwork.holograms.gui;

import com.rednetwork.holograms.RedHologramsPlugin;
import com.rednetwork.holograms.manager.HologramManager;
import com.rednetwork.holograms.model.EffectType;
import com.rednetwork.holograms.model.HologramData;
import com.rednetwork.holograms.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class HologramGuiManager {

    private static final int PAGE_SIZE = 27;

    public static final class HologramGuiHolder implements InventoryHolder {
        private final int page;
        private Inventory inventory;

        public HologramGuiHolder(int page) {
            this.page = page;
        }

        public int getPage() {
            return page;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final RedHologramsPlugin plugin;
    private final HologramManager manager;
    private final NamespacedKey guiHoloKey;
    private final NamespacedKey guiNavKey;
    private final Map<String, Integer> presetCycleIndex = new ConcurrentHashMap<>();

    public HologramGuiManager(RedHologramsPlugin plugin, HologramManager manager) {
        this.plugin = plugin;
        this.manager = manager;
        this.guiHoloKey = new NamespacedKey(plugin, "gui_holo_id");
        this.guiNavKey = new NamespacedKey(plugin, "gui_nav");
    }

    public void open(Player player, int page) {
        List<HologramData> list = new ArrayList<>(manager.getAll());
        int totalPages = Math.max(1, (int) Math.ceil((double) list.size() / PAGE_SIZE));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));

        HologramGuiHolder holder = new HologramGuiHolder(safePage);
        String title = totalPages > 1
            ? "<dark_gray>RedHolograms — Lista (" + (safePage + 1) + "/" + totalPages + ")"
            : "<dark_gray>RedHolograms — Hologramas";
        Inventory inv = Bukkit.createInventory(holder, 36, TextUtil.parse(title));
        holder.setInventory(inv);

        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, list.size());
        for (int i = start; i < end; i++) {
            inv.setItem(i - start, buildHologramItem(list.get(i)));
        }

        if (list.isEmpty()) {
            inv.setItem(13, buildEmptyItem());
        }

        if (safePage > 0) {
            inv.setItem(27, buildNavItem(Material.ARROW, "<#C9CFD4>Página Anterior</#C9CFD4>", "prev"));
        }
        if (safePage + 1 < totalPages) {
            inv.setItem(35, buildNavItem(Material.ARROW, "<#C9CFD4>Próxima Página</#C9CFD4>", "next"));
        }

        player.openInventory(inv);
    }

    public void handleClick(Player player, int page, ItemStack clicked, ClickType clickType) {
        if (clicked == null || clicked.getType().isAir() || !clicked.hasItemMeta()) {
            return;
        }
        ItemMeta meta = clicked.getItemMeta();
        String nav = meta.getPersistentDataContainer().get(guiNavKey, PersistentDataType.STRING);
        if (nav != null) {
            if (nav.equals("prev")) {
                open(player, page - 1);
            } else if (nav.equals("next")) {
                open(player, page + 1);
            }
            return;
        }

        String id = meta.getPersistentDataContainer().get(guiHoloKey, PersistentDataType.STRING);
        if (id == null) {
            return;
        }
        HologramData data = manager.get(id);
        if (data == null) {
            open(player, page);
            return;
        }

        if (clickType == ClickType.SHIFT_LEFT) {
            data.setEnabled(!data.isEnabled());
            manager.updateAndSave(data);
            player.sendMessage(TextUtil.parse(
                "<#9958F3>Holograma <#FFFFFF>" + data.getId() + "</#FFFFFF> agora está "
                + (data.isEnabled() ? "<#2DCA70>ᴀᴛɪᴠᴏ</#2DCA70>." : "<#E22C27>ɪɴᴀᴛɪᴠᴏ</#E22C27>.")
            ));
            open(player, page);
        } else if (clickType == ClickType.SHIFT_RIGHT) {
            int nextIdx = (presetCycleIndex.getOrDefault(data.getId(), -1) + 1) % HologramManager.PRESETS.size();
            presetCycleIndex.put(data.getId(), nextIdx);
            String preset = HologramManager.PRESETS.get(nextIdx);
            manager.applyPreset(data, preset);
            player.sendMessage(TextUtil.parse(
                "<#2DCA70>Preset <#FCD04F>" + preset + "</#FCD04F> aplicado em <#FFFFFF>" + data.getId() + "</#FFFFFF>!"
            ));
            open(player, page);
        } else if (clickType == ClickType.RIGHT) {
            player.closeInventory();
            plugin.getHologramCommand().sendInfo(player, data);
        } else {
            Location loc = data.toLocation();
            player.closeInventory();
            if (loc == null) {
                player.sendMessage(TextUtil.parse("<#E22C27>Mundo '<#FFFFFF>" + data.getWorldName() + "</#FFFFFF>' não está carregado.</#E22C27>"));
                return;
            }
            player.teleport(loc);
            player.sendMessage(TextUtil.parse("<#2DCA70>Teleportado para o holograma <#FFFFFF>" + data.getId() + "</#FFFFFF>!</#2DCA70>"));
        }
    }

    private ItemStack buildHologramItem(HologramData data) {
        Material mat = !data.isEnabled()
            ? Material.GRAY_DYE
            : (data.getEffects().isEmpty() ? Material.NAME_TAG : Material.AMETHYST_SHARD);
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        String title = data.isEnabled()
            ? "<gradient:#9958F3:#AF7DF5>" + data.getId() + "</gradient>"
            : "<#E22C27>" + data.getId() + "</#E22C27>";
        meta.displayName(TextUtil.parseItemText(title));

        String coords = String.format(Locale.US, "%.2f, %.2f, %.2f", data.getX(), data.getY(), data.getZ());
        List<String> activeEffects = new ArrayList<>();
        for (EffectType type : data.getEffects().keySet()) {
            if (data.hasActiveEffect(type)) {
                activeEffects.add(type.getKey());
            }
        }
        String effectsStr = activeEffects.isEmpty() ? "Nenhum" : String.join(", ", activeEffects);

        List<String> lore = List.of(
            "<#828A92>Mundo: <#FFFFFF>" + data.getWorldName() + "</#FFFFFF> (" + coords + ")</#828A92>",
            "",
            "<gradient:#9958F3:#AF7DF5><bold>Propriedades:</bold></gradient>",
            " <#C9CFD4>Linhas:</#C9CFD4> <#FFFFFF>" + data.getLines().size() + "</#FFFFFF>",
            " <#C9CFD4>Escala:</#C9CFD4> <#FFFFFF>" + data.getScaleX() + ", " + data.getScaleY() + ", " + data.getScaleZ() + "</#FFFFFF>",
            " <#C9CFD4>Billboard:</#C9CFD4> <#FFFFFF>" + data.getBillboard().name() + "</#FFFFFF>",
            " <#C9CFD4>Efeitos:</#C9CFD4> <#FCD04F>" + effectsStr + "</#FCD04F>",
            "",
            (data.isEnabled()
                ? "<gradient:#2DCA70:#5BD48E>▍</gradient> <#C9CFD4>Estado:</#C9CFD4> <#5BD48E>ᴀᴛɪᴠᴏ</#5BD48E>"
                : "<#E22C27>▍</#E22C27> <#C9CFD4>Estado:</#C9CFD4> <#E22C27>ɪɴᴀᴛɪᴠᴏ</#E22C27>"),
            "",
            "<#00BAD1>Esquerdo:</#00BAD1> <#C9CFD4>Teleportar.</#C9CFD4> <#828A92>|</#828A92> <#00BAD1>Direito:</#00BAD1> <#C9CFD4>Ver info.</#C9CFD4>",
            "<#FCD04F>Shift+Esq:</#FCD04F> <#C9CFD4>Ativar/Desativar.</#C9CFD4> <#828A92>|</#828A92> <#FCD04F>Shift+Dir:</#FCD04F> <#C9CFD4>Trocar preset.</#C9CFD4>"
        );
        meta.lore(TextUtil.parseItemLore(lore));
        if (!activeEffects.isEmpty() && data.isEnabled()) {
            meta.setEnchantmentGlintOverride(true);
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        meta.getPersistentDataContainer().set(guiHoloKey, PersistentDataType.STRING, data.getId());
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack buildEmptyItem() {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.parseItemText("<#E22C27>Nenhum holograma criado</#E22C27>"));
            meta.lore(TextUtil.parseItemLore(List.of(
                "<#828A92>Use /rh create <id> [texto] para</#828A92>",
                "<#828A92>criar seu primeiro holograma.</#828A92>",
                "",
                "<#E22C27>ʟɪꜱᴛᴀ ᴠᴀᴢɪᴀ.</#E22C27>"
            )));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack buildNavItem(Material material, String name, String navAction) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.parseItemText(name));
            meta.lore(TextUtil.parseItemLore(List.of(
                "<#828A92>Navegar entre páginas.</#828A92>",
                "",
                "<#C9CFD4>Clique para abrir.</#C9CFD4>"
            )));
            meta.getPersistentDataContainer().set(guiNavKey, PersistentDataType.STRING, navAction);
            item.setItemMeta(meta);
        }
        return item;
    }
}
