package it.bitrule.trade.usecase;

import dev.triumphteam.gui.builder.item.ItemBuilder;
import dev.triumphteam.gui.guis.Gui;
import dev.triumphteam.gui.guis.GuiItem;
import it.bitrule.trade.MessageAssets;
import it.bitrule.trade.component.Transaction;
import it.bitrule.trade.manager.TradeManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.*;

public final class ShowMainMenuUseCase {

    public final static @NonNull Map<UUID, Gui> GUIS = new HashMap<>();
    public final static @NonNull Set<UUID> WRITING = new HashSet<>();

    private static final int[] RED_GLASS_SLOT = new int[]{13, 22, 31, 40, 49};
    private static final int[] BLACK_GLASS_SLOT = new int[]{1,2,6,7};

    public static final int[] VIEWER_SLOT = new int[]{
            9,10,11,12,
            18,19,20,21,
            27,28,29,30,
            36,37,38,39,
            45,46,47,48
    };

    public void execute(final @NonNull Player sender, final @NonNull Player recipient, final @NonNull Transaction transaction) {
        Gui gui = Gui.gui()
                .rows(6)
                .disableItemDrop()
                .title(MessageAssets.MENU_TITLE.build(recipient.getName()))
                .create();

        gui.setItem(
                0,
                ItemBuilder.skull()
                        .owner(sender)
                        .name(Component.text(sender.getName(), NamedTextColor.GREEN))
                        .asGuiItem()
        );
        gui.setItem(
                8,
                ItemBuilder.skull()
                        .owner(recipient)
                        .name(Component.text(recipient.getName(), NamedTextColor.YELLOW))
                        .asGuiItem()
        );

        gui.setItem(
                Arrays.stream(BLACK_GLASS_SLOT).boxed().toList(),
                ItemBuilder.from(Material.BLACK_STAINED_GLASS_PANE)
                        .name(Component.empty())
                        .lore(Component.empty())
                        .asGuiItem()
        );

        gui.setItem(
                Arrays.stream(RED_GLASS_SLOT).boxed().toList(),
                ItemBuilder.from(Material.RED_STAINED_GLASS_PANE)
                        .name(Component.empty())
                        .lore(Component.empty())
                        .asGuiItem()
        );

        gui.setItem(
                3,
                TradeReadyUseCase.getSelfReadyItemStack(sender, recipient.getName(), 7)
        );
        gui.setItem(
                4,
                ItemBuilder.from(Material.BARRIER)
                        .name(Component.text("Close", NamedTextColor.RED))
                        .lore(Component.empty())
                        .asGuiItem(clickEvent -> {
                            clickEvent.setCancelled(true);
                            sender.closeInventory();
                        })
        );

        gui.setItem(
                5,
                new GuiItem(TradeReadyUseCase.getOtherReadyItemStack(
                        recipient.getName(),
                        sender.getUniqueId().equals(transaction.getSender()) ? transaction.isReceptorReady() : transaction.isSenderReady())
                )
        );

        for (final int selfSlot : VIEWER_SLOT) {
            gui.setItem(selfSlot, new GuiItem(noOfferItemStack(selfSlot)));

            gui.setItem(
                    SynchronizeUseCase.slotToViewer(selfSlot),
                    new GuiItem(oppositeNoOfferItemStack())
            );
        }

        gui.setDefaultClickAction(TradeManager.getInstance()::clickEvent);
        gui.setDragAction(TradeManager.getInstance()::dragEvent);

        gui.open(sender);
        GUIS.put(sender.getUniqueId(), gui);
    }

    public static @NonNull ItemStack noOfferItemStack(final int slot) {
        return ItemBuilder.from(Material.GRAY_DYE)
                .name(Component.text("No Offer", NamedTextColor.DARK_GRAY)
                        .decoration(TextDecoration.ITALIC, false)
                        .decoration(TextDecoration.BOLD, true)
                )
                .lore(
                        Component.text("Click an item from your inventory, or", NamedTextColor.GRAY)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("this Dye to select a Currency", NamedTextColor.GRAY)
                                .decoration(TextDecoration.ITALIC, false)
                )
                .setNbt(TradeClickEventUseCase.NBT_KEY, String.valueOf(slot))
                .build();
    }

    public static @NonNull ItemStack oppositeNoOfferItemStack() {
        return ItemBuilder.from(Material.GRAY_DYE)
                .name(Component.text("No Offer", NamedTextColor.DARK_GRAY)
                        .decoration(TextDecoration.ITALIC, false)
                        .decoration(TextDecoration.BOLD, true)
                )
                .build();
    }
}