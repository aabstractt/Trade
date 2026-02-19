package it.bitrule.trade.usecase;

import dev.triumphteam.gui.components.util.ItemNbt;
import dev.triumphteam.gui.guis.BaseGui;
import dev.triumphteam.gui.guis.GuiItem;
import it.bitrule.trade.component.Transaction;
import it.bitrule.trade.registry.RequestsRegistry;
import it.bitrule.trade.registry.TransactionRegistry;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.logging.Logger;

public final class TradeClickEventUseCase extends SynchronizeUseCase {

    public final static @NonNull String NBT_KEY = "trade-slot";

    private final @NonNull ShowCurrenciesMenuUseCase showCurrenciesMenuUseCase;
    private final @NonNull JavaPlugin owner;

    public TradeClickEventUseCase(
            final @NonNull ShowCurrenciesMenuUseCase showCurrenciesMenuUseCase,
            final @NonNull TransactionRegistry transactionRegistry,
            final @NonNull RequestsRegistry requestsRegistry,
            final @NonNull JavaPlugin owner,
            final @NonNull Logger logger
    ) {
        super(transactionRegistry, requestsRegistry, logger);

        this.showCurrenciesMenuUseCase = showCurrenciesMenuUseCase;
        this.owner = owner;
    }

    public boolean submit(@NonNull Player player, @NonNull InventoryClickEvent clickEvent) {
        Inventory clickedInventory = clickEvent.getClickedInventory();
        if (clickedInventory == null) {
            throw new IllegalStateException("Trying to handle a click outside of an inventory.");
        }

        if (clickedInventory.getType().equals(InventoryType.PLAYER) && !clickEvent.isShiftClick()) return false;

        Transaction transaction = this.transactionRegistry.findByPlayer(player.getUniqueId());
        if (transaction == null) {
            throw new IllegalStateException("No transaction found for player: " + player.getName());
        }

        if (transaction.isCancelled()) {
            throw new IllegalStateException("Transaction for player " + player.getName() + " has been cancelled.");
        }

        if (transaction.getClickedValue(player.getUniqueId())) return true;
        if (transaction.getReadyState(player.getUniqueId())) return true;

        if (transaction.isEnded()) return true;

        boolean shiftClick = clickEvent.isShiftClick() && clickedInventory.getType().equals(InventoryType.PLAYER);

        // Cancel the event if the clicked slot is not part of the viewer slots
        if (!shiftClick && Arrays.stream(ShowMainMenuUseCase.VIEWER_SLOT).noneMatch(slot -> slot == clickEvent.getSlot())) return true;

        transaction.setClickedValue(player.getUniqueId(), true);

        final Inventory destinationInventory = clickEvent.getView().getTopInventory();

        // If is a shift click, we handle the item stack movement
        // and set the current item to the result of that operation.
        // Otherwise, we just let the click event proceed normally.
        if (shiftClick) {
            clickEvent.setCurrentItem(this.handleShiftClick(
                    destinationInventory,
                    clickEvent.getCurrentItem()
            ));

            clickEvent.setCancelled(true);
        } else {
            clickEvent.setCancelled(this.handleDefaultClick(player, transaction, clickEvent));
        }

        // This will help to compare the difference of contents before and after the click
        // to know the items that were moved or changed.
        ItemStack[] oldContents = destinationInventory.getContents();
        Bukkit.getScheduler().runTask(
                this.owner,
                () -> {
                    // Synchronize the inventories of the player and the transaction
                    this.synchronize(player, transaction, oldContents, destinationInventory);
                }
        );

        Bukkit.getScheduler().runTaskLater(
                this.owner,
                () -> transaction.setClickedValue(player.getUniqueId(), false),
                2
        );

        return clickEvent.isCancelled();
    }

    private @Nullable ItemStack handleShiftClick(@NonNull Inventory destinationInventory, @Nullable ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty()) return null;

        for (final int viewerSlot : ShowMainMenuUseCase.VIEWER_SLOT) {
            final ItemStack itemStackAt = destinationInventory.getItem(viewerSlot);
            if (itemStackAt == null || ItemNbt.getString(itemStackAt, NBT_KEY) != null || itemStackAt.isEmpty()) {
                destinationInventory.setItem(viewerSlot, itemStack);
                return null; // Item has been added to an empty slot
            }

            if (!itemStackAt.isSimilar(itemStack)) continue;

            int spaceLeft = itemStackAt.getMaxStackSize() - itemStackAt.getAmount();
            if (spaceLeft <= 0) continue;

            int toAdd = Math.min(spaceLeft, itemStack.getAmount());
            itemStackAt.setAmount(itemStackAt.getAmount() + toAdd);
            itemStack.setAmount(itemStack.getAmount() - toAdd);

            destinationInventory.setItem(viewerSlot, itemStackAt);

            if (itemStack.getAmount() <= 0) return null; // All items have been added
        }

        // If we reach here, it means there are still items left to add
        return itemStack; // Return the remaining items that could not be added
    }

    private boolean handleDefaultClick(
            final @NonNull Player sender,
            final @NonNull Transaction transaction,
            final @NonNull InventoryClickEvent clickEvent
    ) {
        final Inventory clickedInventory = clickEvent.getClickedInventory();
        if (clickedInventory == null) {
            throw new IllegalStateException("Trying to handle a click outside of an inventory.");
        }

        final ItemStack currentItemStack = clickEvent.getCurrentItem();
        if (currentItemStack == null || currentItemStack.isEmpty()) {
            throw new IllegalStateException("The current item stack is null or empty.");
        }

        if (!(clickedInventory.getHolder() instanceof BaseGui gui)) {
            throw new IllegalStateException("The inventory holder is not an instance of BaseGui.");
        }

        if (clickEvent.getClick().equals(ClickType.RIGHT)) {
            if (ItemNbt.getString(currentItemStack, NBT_KEY) == null) return true;

            this.showCurrenciesMenuUseCase.execute(sender, clickEvent.getSlot(), transaction);
            return true;
        }

        if (clickEvent.getClick().name().endsWith("DROP")) {
            final String currencyKey = ItemNbt.getString(currentItemStack, ShowCurrenciesMenuUseCase.CURRENCY_KEY);
            if (currencyKey == null) return true;

            final Map<String, Integer> currencies = transaction.getCurrencies(sender.getUniqueId());

            if (currencies.remove(currencyKey) == null) return true;

            Bukkit.getScheduler().runTask(
                    this.owner,
                    () -> gui.updateItem(clickEvent.getSlot(), ShowMainMenuUseCase.noOfferItemStack(clickEvent.getSlot()))
            );

            return true;
        }

        final ItemStack cursorItemStack = clickEvent.getCursor();
        if (cursorItemStack.isEmpty()) {
            if (ItemNbt.getString(currentItemStack, NBT_KEY) != null) return true;

            Bukkit.getScheduler().runTask(
                    this.owner,
                    () -> gui.updateItem(clickEvent.getSlot(), ShowMainMenuUseCase.noOfferItemStack(clickEvent.getSlot()))
            );

            return false;
        }

        final GuiItem guiItem = gui.getGuiItem(clickEvent.getSlot());
        if (guiItem == null) {
            throw new IllegalStateException("The GUI Item at slot " + clickEvent.getSlot() + " is null.");
        }

        final ItemStack c = cursorItemStack.clone();
        guiItem.setItemStack(c);

        Bukkit.getScheduler().runTask(
                this.owner,
                () -> {
                    gui.updateItem(clickEvent.getSlot(), guiItem);
                    sender.setItemOnCursor(ItemStack.empty());
                }
        );

        return false;
    }
}