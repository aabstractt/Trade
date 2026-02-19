package it.bitrule.trade;

import dev.triumphteam.gui.guis.Gui;
import it.bitrule.trade.manager.TradeManager;
import it.bitrule.trade.usecase.ShowMainMenuUseCase;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class Trade extends JavaPlugin {

    public void onEnable() {
        this.saveResource("messages.yml", true);

        MessageAssets.adjustInternal(YamlConfiguration.loadConfiguration(new File(this.getDataFolder(), "messages.yml")));

        TradeManager.getInstance().inject(this);
    }

    @Override
    public void onDisable() {
        for (final Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            final Gui gui = ShowMainMenuUseCase.GUIS.remove(onlinePlayer.getUniqueId());
            if (gui == null) continue;

            TradeManager.getInstance().cancel(onlinePlayer, gui.getInventory());
        }
    }
}