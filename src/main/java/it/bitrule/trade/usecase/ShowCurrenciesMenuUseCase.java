package it.bitrule.trade.usecase;

import dev.triumphteam.gui.builder.item.ItemBuilder;
import dev.triumphteam.gui.guis.Gui;
import it.bitrule.trade.listener.InventoryCloseListener;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.Map;

@RequiredArgsConstructor
public final class ShowCurrenciesMenuUseCase {

    public final static @NonNull Map<String, Material> TEST_CURRENCIES = new LinkedHashMap<>();

    static {
        TEST_CURRENCIES.put("Vanilla", Material.EMERALD);
        TEST_CURRENCIES.put("Shards", Material.CHEST_MINECART);
        TEST_CURRENCIES.put("Coins", Material.TRIPWIRE_HOOK);
    }

    private final @NonNull Map<String, Material> currencies;

    public void execute(final @NonNull Player sender) {
        final Gui gui = Gui.gui()
                .rows(3)
                .disableAllInteractions()
                .title(Component.text("Select Offer Type"))
                .create();

        int slot = 10;
        for (final Map.Entry<String, Material> entry : currencies.entrySet()) {
            gui.setItem(
                    slot,
                    ItemBuilder.from(entry.getValue())
                            .name(Component.text(entry.getKey(), NamedTextColor.GREEN)
                                    .decoration(TextDecoration.ITALIC, false)
                            )
                            .asGuiItem(clickEvent -> clickEvent.setCancelled(true))
            );
            slot += 2;
        }

        gui.getFiller().fill(ItemBuilder.from(Material.BLACK_STAINED_GLASS_PANE)
                .name(Component.empty())
                .asGuiItem()
        );

        InventoryCloseListener.OPENING_NEW.add(sender.getUniqueId());
        gui.open(sender);
    }
}