package com.rednetwork.holograms;

import com.rednetwork.holograms.command.HologramCommand;
import com.rednetwork.holograms.gui.HologramGuiManager;
import com.rednetwork.holograms.listener.HologramListener;
import com.rednetwork.holograms.manager.HologramAnimator;
import com.rednetwork.holograms.manager.HologramManager;
import com.rednetwork.holograms.storage.HologramStorage;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class RedHologramsPlugin extends JavaPlugin {

    private HologramStorage storage;
    private HologramManager hologramManager;
    private HologramAnimator animator;
    private HologramGuiManager guiManager;
    private HologramCommand hologramCommand;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.storage = new HologramStorage(this);
        this.hologramManager = new HologramManager(this, storage);
        this.animator = new HologramAnimator(this, hologramManager);
        this.guiManager = new HologramGuiManager(this, hologramManager);
        this.hologramCommand = new HologramCommand(this, hologramManager, guiManager);

        this.hologramManager.loadAll();
        this.animator.start();

        Bukkit.getPluginManager().registerEvents(
            new HologramListener(hologramManager, guiManager),
            this
        );

        PluginCommand cmd = getCommand("redholograms");
        if (cmd != null) {
            cmd.setExecutor(hologramCommand);
            cmd.setTabCompleter(hologramCommand);
        }

        getLogger().info("RedHolograms ativado! Hologramas carregados: " + hologramManager.getAll().size());
    }

    @Override
    public void onDisable() {
        if (animator != null) {
            animator.stop();
        }
        if (hologramManager != null) {
            hologramManager.shutdown();
        }
    }

    public void reloadPlugin() {
        reloadConfig();
        hologramManager.reload();
        animator.start();
    }

    public HologramManager getHologramManager() {
        return hologramManager;
    }

    public HologramCommand getHologramCommand() {
        return hologramCommand;
    }
}
