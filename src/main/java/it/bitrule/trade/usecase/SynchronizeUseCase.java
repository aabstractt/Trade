package it.bitrule.trade.usecase;

import dev.triumphteam.gui.builder.item.ItemBuilder;
import dev.triumphteam.gui.components.util.ItemNbt;
import dev.triumphteam.gui.guis.BaseGui;
import it.bitrule.trade.component.ChangedItemStack;
import it.bitrule.trade.component.Transaction;
import it.bitrule.trade.registry.RequestsRegistry;
import it.bitrule.trade.registry.TransactionRegistry;
import lombok.NonNull;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

abstract class SynchronizeUseCase extends TradeUseCase {

    SynchronizeUseCase(
            final @NonNull TransactionRegistry transactionRegistry,
            final @NonNull RequestsRegistry requestsRegistry,
            final @NonNull Logger logger
    ) {
        super(transactionRegistry, requestsRegistry, logger);
    }

    /**
     * Synchronizes the inventories of the player and the transaction.
     * This method is called when the player clicks on the trade GUI.
     * It updates the items in the trade GUI and the transaction
     * based on the player's actions.
     * @param player the player who clicked on the trade GUI
     * @param transaction the transaction associated with the trade
     * @param oldContents the contents of the inventory before the click. It is annotated as @Nullable just for the Class Type, then the array is never null.
     * @param from the inventory from which the click originated
     */
    protected void synchronize(
            @NonNull Player player,
            @NonNull Transaction transaction,
            @Nullable ItemStack @NonNull [] oldContents,
            @NonNull Inventory from
    ) {
        UUID recipientId;
        if (transaction.getSender().equals(player.getUniqueId())) {
            recipientId = transaction.getReceptor();
        } else {
            recipientId = transaction.getSender();
        }

        // If the recipient is not viewing a trade GUI, we cancel the click event
        Inventory recipientInventory = Optional.ofNullable(Bukkit.getPlayer(recipientId))
                .filter(Player::isConnected)
                .map(Player::getOpenInventory)
                .map(org.bukkit.inventory.InventoryView::getTopInventory)
                .orElse(null);
        if (recipientInventory == null || !(recipientInventory.getHolder() instanceof BaseGui)) {
            player.closeInventory();
            return;
        }

        for (int slot : ShowMainMenuUseCase.VIEWER_SLOT) {
            ItemStack itemStack = from.getItem(slot);
            if (itemStack == null || itemStack.isEmpty()) itemStack = new ItemStack(Material.AIR);

            if (ItemNbt.getString(itemStack, TradeClickEventUseCase.NBT_KEY) != null) {
                itemStack = ItemBuilder.from(Material.GRAY_DYE)
                        .name(Component.text("No Offer", NamedTextColor.DARK_GRAY)
                                .decoration(TextDecoration.ITALIC, false)
                                .decoration(TextDecoration.BOLD, true)
                        )
                        .build();
            }

            recipientInventory.setItem(slotToViewer(slot), itemStack);
        }

        // This set will hold the items that were changed during the synchronization.
        // It will be used to determine what items were added, removed, or changed
        // in the trade GUI after the player clicked on it.
        // After comparing the contents of the inventories and knowing what items were changed,
        // we're going to call an event to log at database the changes made at the transaction.
        Set<ChangedItemStack> changedItems = new HashSet<>();

        // After synchronizing the inventories, we're going to compare the contents
        // to see if there was any change and where it was made.
        ItemStack[] newContents = from.getContents();
        for (int i = 0; i < newContents.length - 1; i++) {
            ItemStack newItem = newContents[i];
            ItemStack oldItem = oldContents[i];

            if (newItem == null && oldItem == null) continue;

            final boolean newItemIsTrade = newItem != null && ItemNbt.getString(newItem, TradeClickEventUseCase.NBT_KEY) != null;
            final boolean oldItemIsTrade = oldItem != null && ItemNbt.getString(oldItem, TradeClickEventUseCase.NBT_KEY) != null;

            if (newItemIsTrade && oldItemIsTrade) continue;

            // If oldItem is null or is a set as trade item, it means the item was added.
            if (oldItem == null || oldItemIsTrade) {
                changedItems.add(new ChangedItemStack(
                        i,
                        player.getName(),
                        null,
                        newItem,
                        ChangedItemStack.ChangeType.ADD
                ));
            } else if (newItem == null || newItemIsTrade) { // If newItem is null or is a set as trade item, it means the item was removed.
                changedItems.add(new ChangedItemStack(
                        i,
                        player.getName(),
                        oldItem,
                        null,
                        ChangedItemStack.ChangeType.REMOVE
                ));
            } else if (!oldItem.equals(newItem)) { // If both items are not null, we check if they are different.
                changedItems.add(new ChangedItemStack(
                        i,
                        player.getName(),
                        oldItem,
                        newItem,
                        ChangedItemStack.ChangeType.CHANGE
                ));
            }
        }

        for (final ChangedItemStack changedItem : changedItems) {
            transaction.getLogs().add(changedItem.asDocument(transaction.getLogs().size() + 1));
        }
    }

    public static int slotToViewer(int slot) {
        return slot + 5;
    }
}