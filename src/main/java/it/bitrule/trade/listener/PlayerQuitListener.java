package it.bitrule.trade.listener;

import dev.triumphteam.gui.guis.Gui;
import it.bitrule.trade.manager.TradeManager;
import it.bitrule.trade.registry.RequestsRegistry;
import it.bitrule.trade.usecase.ShowMainMenuUseCase;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

@RequiredArgsConstructor
public final class PlayerQuitListener implements Listener {

    /**
     * Registry for managing trade requests.
     */
    private final @NonNull RequestsRegistry requestsRegistry;

    @EventHandler
    public void onPlayerQuitEvent(@NonNull final PlayerQuitEvent ev) {
        final Player player = ev.getPlayer();

        final Gui gui = ShowMainMenuUseCase.GUIS.remove(player.getUniqueId());
        if (gui != null) {
            TradeManager.getInstance().cancel(player, gui.getInventory());
        }

        this.requestsRegistry.clearReceptors(player.getUniqueId());
        this.requestsRegistry.clearSent(player.getUniqueId());
    }
}