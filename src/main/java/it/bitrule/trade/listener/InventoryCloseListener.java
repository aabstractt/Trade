package it.bitrule.trade.listener;

import dev.triumphteam.gui.guis.BaseGui;
import dev.triumphteam.gui.guis.Gui;
import it.bitrule.trade.Trade;
import it.bitrule.trade.manager.TradeManager;
import it.bitrule.trade.usecase.ShowMainMenuUseCase;
import lombok.NonNull;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.InventoryHolder;

import java.util.*;

public final class InventoryCloseListener implements Listener {

    public final static @NonNull Set<UUID> OPENING_NEW = new HashSet<>();

    @EventHandler
    public void onInventoryCloseEvent(@NonNull final InventoryCloseEvent ev) {
        final InventoryHolder holder = ev.getInventory().getHolder();
        if (!(holder instanceof BaseGui)) return;

        Player player = Optional.of(ev.getPlayer())
                .filter(Player.class::isInstance)
                .map(Player.class::cast)
                .orElse(null);
        if (player == null) {
            throw new IllegalStateException("InventoryCloseEvent was triggered by a non-player entity.");
        }

        if (OPENING_NEW.remove(player.getUniqueId()) && ev.getReason().equals(InventoryCloseEvent.Reason.OPEN_NEW)) return;

        System.out.println("Reason: " + ev.getReason());
        if (ShowMainMenuUseCase.WRITING.remove(player.getUniqueId())) return;

        if (!MiniMessage.miniMessage().serialize(((BaseGui) holder).title()).contains("Select Offer Type")) {
            TradeManager.getInstance().cancel(player, ev.getInventory());
            return;
        }

        final Gui mainGui = ShowMainMenuUseCase.GUIS.get(player.getUniqueId());
        if (mainGui == null) return;

        Bukkit.getScheduler().runTask(
                Trade.getPlugin(Trade.class),
                () -> mainGui.open(player)
        );
    }
}