package com.Nightsky.playerDataEdit.menus;

import com.Nightsky.playerDataEdit.nbt.nbtEditItems;
import com.Nightsky.playerDataEdit.nbt.nbtEditTypes;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.NbtView;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Step;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.TypePurpose;

final class nbtTypeMenu {

    static final int SIZE = 27;
    static final int BACK_SLOT = 26;
    private static final String PERMISSION = "playerdataedit.nbt.type";

    private static final int[] TYPE_SLOTS = {
            10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23
    };

    private nbtTypeMenu() {
    }

    interface Callback {

        void onSelect(Player viewer, NbtView view, List<Step> path, int page,
                      TypePurpose purpose, nbtEditTypes.TypeOption option);

        void onBack(Player viewer, NbtView view, List<Step> path, int page);
    }

    static void open(Player viewer, NbtView view, List<Step> path, int page, TypePurpose purpose, Callback callback) {
        if (!ensurePermission(viewer)) {
            return;
        }

        nbtEditTypes.TypeOption[] options = purpose == TypePurpose.FIELD ? nbtEditTypes.FIELD_TYPES : nbtEditTypes.LIST_ELEMENT_TYPES;
        Holder holder = new Holder(view, path, page, purpose, options, callback);
        Inventory menu = Bukkit.createInventory(holder, SIZE, buildTitle(purpose));
        holder.setMenu(menu);

        for (int index = 0; index < options.length && index < TYPE_SLOTS.length; index++) {
            menu.setItem(TYPE_SLOTS[index], nbtEditItems.createTypeItem(options[index]));
        }
        menu.setItem(BACK_SLOT, nbtEditItems.createButton("ARROW", "ARROW", "Back",
                "Returns to the NBT menu."));

        viewer.openInventory(menu);
    }

    static void handleClick(Player viewer, Holder holder, InventoryClickEvent event) {
        if (!ensurePermission(viewer)) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot == BACK_SLOT) {
            holder.callback.onBack(viewer, holder.view, holder.path, holder.page);
            return;
        }

        nbtEditTypes.TypeOption option = holder.optionAt(slot);
        if (option == null) {
            return;
        }
        holder.callback.onSelect(viewer, holder.view, holder.path, holder.page, holder.purpose, option);
    }

    private static boolean ensurePermission(Player viewer) {
        if (viewer.hasPermission(PERMISSION)) {
            return true;
        }
        viewer.closeInventory();
        viewer.sendMessage(ChatColor.RED + "You do not have permission to open this menu.");
        return false;
    }

    private static String buildTitle(TypePurpose purpose) {
        switch (purpose) {
            case NEW_LIST_FIELD:
                return ChatColor.DARK_GRAY + "List Element Type";
            case EMPTY_LIST_ELEMENT:
                return ChatColor.DARK_GRAY + "Add List Element";
            case FIELD:
            default:
                return ChatColor.DARK_GRAY + "Add NBT Field";
        }
    }

    static final class Holder implements InventoryHolder {

        final NbtView view;
        final List<Step> path;
        final int page;
        final TypePurpose purpose;
        final Map<Integer, nbtEditTypes.TypeOption> options = new HashMap<>();
        final Callback callback;
        private Inventory menu;

        private Holder(NbtView view, List<Step> path, int page, TypePurpose purpose, nbtEditTypes.TypeOption[] typeOptions, Callback callback) {
            this.view = view;
            this.path = new ArrayList<>(path);
            this.page = page;
            this.purpose = purpose;
            this.callback = callback;
            for (int index = 0; index < typeOptions.length && index < TYPE_SLOTS.length; index++) {
                options.put(TYPE_SLOTS[index], typeOptions[index]);
            }
        }

        static Holder from(Inventory inventory) {
            return inventory != null && inventory.getHolder() instanceof Holder ? (Holder) inventory.getHolder() : null;
        }

        private void setMenu(Inventory menu) {
            this.menu = menu;
        }

        private nbtEditTypes.TypeOption optionAt(int slot) {
            return options.get(slot);
        }

        @Override
        public Inventory getInventory() {
            return menu;
        }
    }
}
