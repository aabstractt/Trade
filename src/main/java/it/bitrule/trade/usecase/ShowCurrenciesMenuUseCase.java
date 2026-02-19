package it.bitrule.trade.usecase;

import de.rapha149.signgui.SignGUI;
import dev.triumphteam.gui.builder.item.ItemBuilder;
import dev.triumphteam.gui.components.util.ItemNbt;
import dev.triumphteam.gui.guis.Gui;
import it.bitrule.trade.Trade;
import it.bitrule.trade.component.Transaction;
import it.bitrule.trade.listener.InventoryCloseListener;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.apache.commons.lang3.math.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

@RequiredArgsConstructor
public final class ShowCurrenciesMenuUseCase {

    public final static @NonNull String CURRENCY_KEY = "trade-currency";

    public final static @NonNull Map<String, Material> TEST_CURRENCIES = new LinkedHashMap<>();

    static {
        TEST_CURRENCIES.put("Vanilla", Material.EMERALD);
        TEST_CURRENCIES.put("Shards", Material.CHEST_MINECART);
        TEST_CURRENCIES.put("Coins", Material.TRIPWIRE_HOOK);
        TEST_CURRENCIES.put("Mystery Dust", Material.REDSTONE);
    }

    private final @NonNull Map<String, Material> currencies;

    public void execute(final @NonNull Player sender, final int clickedSlot, final @NonNull Transaction transaction) {
        final Gui gui = Gui.gui()
                .rows(3)
                .disableAllInteractions()
                .title(Component.text("Select Offer Type"))
                .create();

        int slot = 10;
        for (final Map.Entry<String, Material> entry : currencies.entrySet()) {
            final Map<String, Integer> currencies = transaction.getCurrencies(sender.getUniqueId());

            final int definedSlot = slot;
            gui.setItem(
                    definedSlot,
                    this.itemBuilder(entry.getValue(), entry.getKey(), true, currencies.getOrDefault(entry.getKey(), 0))
                            .asGuiItem(clickEvent -> {
                                clickEvent.setCancelled(true);

                                final Gui mainGui = ShowMainMenuUseCase.GUIS.get(sender.getUniqueId());
                                if (mainGui == null) return;

                                final boolean canEdit = Optional.ofNullable(mainGui.getGuiItem(clickedSlot))
                                        .map(guiItem -> ItemNbt.getString(guiItem.getItemStack(), ShowCurrenciesMenuUseCase.CURRENCY_KEY))
                                        .map(currencyKey -> Objects.equals(currencyKey, entry.getKey()))
                                        .orElse(true);
                                if (!canEdit) return;

                                try {
                                    ShowMainMenuUseCase.WRITING.add(sender.getUniqueId());
                                    SignGUI.builder()
                                            .setLine(1, "^^^^^^^^^^")
                                            .setLine(2, "How much?")
                                            .setLine(3, "Currency = " + entry.getKey())
                                            .setType(Material.OAK_SIGN)
                                            .setHandler((player, result) -> {
                                                try {
                                                    final String input = result.getLineWithoutColor(0);
                                                    if (input.isBlank()) {
                                                        player.sendMessage(
                                                                Component.text("You must enter a value.", NamedTextColor.RED)
                                                        );
                                                    } else if (!NumberUtils.isDigits(input)) {
                                                        player.sendMessage(
                                                                Component.text("You must enter a number.", NamedTextColor.RED)
                                                        );
                                                    } else {
                                                        final Gui oppositeGui = transaction.getGui(sender.getUniqueId());
                                                        if (oppositeGui == null) return Collections.emptyList();

                                                        int amount = Integer.parseInt(input);
                                                        gui.updateItem(
                                                                definedSlot,
                                                                this.itemBuilder(entry.getValue(), entry.getKey(), true, Math.max(amount, 0)).build()
                                                        );

                                                        if (amount > 0) {
                                                            final ItemStack currencyItemStack = this.itemBuilder(entry.getValue(), entry.getKey(), false, amount)
                                                                    .setNbt(CURRENCY_KEY, entry.getKey())
                                                                    .build();
                                                            oppositeGui.updateItem(SynchronizeUseCase.slotToViewer(clickedSlot), currencyItemStack);
                                                            mainGui.updateItem(clickedSlot, currencyItemStack);

                                                            currencies.put(entry.getKey(), amount);
                                                        } else {
                                                            mainGui.updateItem(
                                                                    clickedSlot,
                                                                    ShowMainMenuUseCase.noOfferItemStack(clickedSlot)
                                                            );
                                                            oppositeGui.updateItem(
                                                                    SynchronizeUseCase.slotToViewer(clickedSlot),
                                                                    ShowMainMenuUseCase.oppositeNoOfferItemStack()
                                                            );

                                                            currencies.remove(entry.getKey());
                                                        }
                                                    }
                                                } catch (Exception e) {
                                                    e.printStackTrace(System.err);
                                                }

                                                Bukkit.getScheduler().runTask(
                                                        Trade.getPlugin(Trade.class),
                                                        () -> gui.open(player)
                                                );

                                                return Collections.emptyList();
                                            })
                                            .build()
                                            .open(sender);
                                } catch (Exception e) {
                                    e.printStackTrace(System.err);
                                }
                            })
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

    private @NonNull ItemBuilder itemBuilder(
            final @NonNull Material material,
            final @NonNull String name,
            final boolean editable,
            final int amount
    ) {
        return ItemBuilder.from(material)
                .name(Component.text(name, NamedTextColor.GREEN)
                        .decoration(TextDecoration.ITALIC, false)
                )
                .lore(list -> {
                    list.add(Component.text("Current: ", NamedTextColor.GRAY)
                            .append(Component.text(String.valueOf(amount), NamedTextColor.YELLOW))
                            .decoration(TextDecoration.ITALIC, false)
                    );

                    if (editable) {
                        list.add(Component.empty());
                        list.add(Component.text("Click to edit", NamedTextColor.GREEN)
                                .decoration(TextDecoration.ITALIC, false)
                        );
                    }
                });
    }
}