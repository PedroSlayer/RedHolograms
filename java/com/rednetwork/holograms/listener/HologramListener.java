package com.rednetwork.holograms.listener;

import com.rednetwork.holograms.gui.HologramGuiManager;
import com.rednetwork.holograms.manager.HologramManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.WorldLoadEvent;

public class HologramListener implements Listener {

    private final HologramManager manager;
    private final HologramGuiManager guiManager;

    public HologramListener(HologramManager manager, HologramGuiManager guiManager) {
        this.manager = manager;
        this.guiManager = guiManager;
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        manager.syncChunk(event.getChunk());
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        manager.syncWorld(event.getWorld());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onGuiClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof HologramGuiManager.HologramGuiHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != null
            && event.getClickedInventory().equals(event.getView().getTopInventory())
            && event.getWhoClicked() instanceof Player player) {
            guiManager.handleClick(player, holder.getPage(), event.getCurrentItem(), event.getClick());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onGuiDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof HologramGuiManager.HologramGuiHolder) {
            event.setCancelled(true);
        }
    }
}
