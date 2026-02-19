package it.bitrule.trade;

import it.bitrule.trade.manager.TradeManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class Trade extends JavaPlugin {

    public void onEnable() {
        this.saveResource("messages.yml", true);

        MessageAssets.adjustInternal(YamlConfiguration.loadConfiguration(new File(this.getDataFolder(), "messages.yml")));

        TradeManager.getInstance().inject(this);
    }
}