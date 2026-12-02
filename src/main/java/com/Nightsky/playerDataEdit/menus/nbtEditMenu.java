package com.Nightsky.playerDataEdit.menus;

import com.Nightsky.playerDataEdit.PlayerDataEdit;
import com.Nightsky.playerDataEdit.nbt.nbtEditActions;
import com.Nightsky.playerDataEdit.nbt.nbtEditData;
import com.Nightsky.playerDataEdit.nbt.nbtEditFormat;
import com.Nightsky.playerDataEdit.nbt.nbtEditItems;
import com.Nightsky.playerDataEdit.nbt.nbtEditParser;
import com.Nightsky.playerDataEdit.nbt.nbtEditStorage;
import com.Nightsky.playerDataEdit.nbt.nbtEditTypes;
import de.tr7zw.nbtapi.NBTType;
import de.tr7zw.nbtapi.iface.ReadWriteNBT;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.ActionKind;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Entry;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.NbtView;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Node;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.PendingAction;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Stage;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Step;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.TypePurpose;

public class nbtEditMenu implements Listener {

    private static final int MENU_SIZE = 54;
    private static final int CONTENT_SLOTS = MENU_SIZE - 9;
    private static final int PREV_PAGE_SLOT = 45;
    private static final int ACTION_SLOT = 46;
    private static final int ROOT_SLOT = 47;
    private static final int BACK_SLOT = 49;
    private static final int NEXT_PAGE_SLOT = 53;
    private static final int EMPTY_SLOT = 22;
    private static final long PENDING_TIMEOUT_MS = 120000L;
    private static final String PERMISSION = "playerdataedit.nbt";

    private static final Map<UUID, PendingAction> PENDING = new ConcurrentHashMap<>();

    private static final nbtTypeMenu.Callback TYPE_MENU_CALLBACK = new nbtTypeMenu.Callback() {
        @Override
        public void onSelect(Player viewer, NbtView view, List<Step> path, int page,
                             TypePurpose purpose, nbtEditTypes.TypeOption option) {
            handleTypeSelection(viewer, view, path, page, purpose, option);
        }

        @Override
        public void onBack(Player viewer, NbtView view, List<Step> path, int page) {
            open(viewer, view, path, page);
        }
    };

    public static void open(Player viewer, UUID targetId, String targetName, int returnPage) {
        if (!ensurePermission(viewer)) {
            return;
        }

        PlayerDataEdit plugin = JavaPlugin.getPlugin(PlayerDataEdit.class);
        PENDING.remove(viewer.getUniqueId());

        String displayName = targetName != null ? targetName : targetId.toString();

        Player target = Bukkit.getPlayer(targetId);
        if (target != null) {
            try {
                target.saveData();
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Failed to save live player data for "
                        + displayName + ": " + e.getMessage());
                viewer.sendMessage(ChatColor.RED + "Failed to save the live player data before editing.");
                return;
            }
        }

        String configured = plugin.getConfig().getString("NBTDirectory", "");
        if (configured == null || configured.isEmpty()) {
            viewer.sendMessage(ChatColor.RED + "NBT directory is not configured. Run /recheckdirectory.");
            return;
        }

        Path serverRoot = plugin.getServer().getWorldContainer().toPath().normalize();
        Path dataFile = serverRoot.resolve(configured).normalize().resolve(targetId.toString() + ".dat");
        if (!Files.isRegularFile(dataFile)) {
            viewer.sendMessage(ChatColor.RED + "Could not find player data file: " + dataFile);
            return;
        }

        ReadWriteNBT root;
        try {
            root = nbtEditStorage.read(dataFile);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("Failed to read player data for " + displayName + ": " + e.getMessage());
            viewer.sendMessage(ChatColor.RED + "Failed to read player data for " + displayName + ".");
            return;
        }

        NbtView view = new NbtView(targetId, displayName, returnPage, dataFile, root);
        open(viewer, view, Collections.emptyList(), 0);
    }

    private static void open(Player viewer, NbtView view, List<Step> path, int page) {
        if (!ensurePermission(viewer)) {
            return;
        }

        Node node;
        try {
            node = nbtEditData.resolve(view.root, path);
        } catch (RuntimeException e) {
            viewer.sendMessage(ChatColor.RED + "Failed to read NBT data at this path.");
            return;
        }

        if (node == null) {
            viewer.sendMessage(ChatColor.RED + "That NBT path is no longer available.");
            openParent(viewer, view, path);
            return;
        }

        List<Entry> entries;
        try {
            entries = nbtEditData.buildEntries(node);
        } catch (RuntimeException e) {
            viewer.sendMessage(ChatColor.RED + "Failed to format NBT data at this path.");
            return;
        }

        int lastPage = Math.max(0, (entries.size() - 1) / CONTENT_SLOTS);
        page = Math.max(0, Math.min(page, lastPage));

        MenuHolder holder = new MenuHolder(view, path, page, entries);
        Inventory menu = Bukkit.createInventory(holder, MENU_SIZE, buildTitle(view, path));
        holder.setMenu(menu);

        int start = page * CONTENT_SLOTS;
        for (int slot = 0; slot < CONTENT_SLOTS && start + slot < entries.size(); slot++) {
            menu.setItem(slot, nbtEditItems.createEntryItem(entries.get(start + slot)));
        }

        if (entries.isEmpty()) {
            menu.setItem(EMPTY_SLOT, nbtEditItems.createEmptyItem(node.type));
        }

        menu.setItem(PREV_PAGE_SLOT, nbtEditItems.createNavButton("Previous Page", page > 0));
        if (!path.isEmpty()) {
            menu.setItem(ROOT_SLOT, nbtEditItems.createButton("COMPASS", "COMPASS", "Root",
                    "Returns to the top level of the player data."));
        }
        menu.setItem(BACK_SLOT, nbtEditItems.createButton("ARROW", "ARROW", "Back", path.isEmpty()
                ? "Returns to the player actions."
                : "Returns to the parent NBT field."));
        menu.setItem(NEXT_PAGE_SLOT, nbtEditItems.createNavButton("Next Page", page < lastPage));

        if (node.type == NBTType.NBTTagCompound) {
            menu.setItem(ACTION_SLOT, nbtEditItems.createButton("NETHER_STAR", "NETHER_STAR", "Add Field",
                    "Create a new field in this compound."));
        } else if (node.type == NBTType.NBTTagList) {
            menu.setItem(ACTION_SLOT, nbtEditItems.createButton("EMERALD", "EMERALD", "Add Element",
                    node.list == null
                            ? "Choose an element type for this empty list."
                            : "Append a new element to this list."));
        } else if (nbtEditData.isArrayType(node.type)) {
            menu.setItem(ACTION_SLOT, nbtEditItems.createButton("ANVIL", "ANVIL", "Replace Array",
                    "Replace this array with new comma-separated values."));
        }

        viewer.openInventory(menu);
    }

    private static void openParent(Player viewer, NbtView view, List<Step> path) {
        if (path.isEmpty()) {
            playerActionMenu.open(viewer, view.targetId, view.targetName, view.returnPage);
        } else {
            open(viewer, view, path.subList(0, path.size() - 1), 0);
        }
    }

    private static String buildTitle(NbtView view, List<Step> path) {
        String title = ChatColor.DARK_GRAY + "NBT: " + view.targetName;
        if (!path.isEmpty()) {
            title += " > " + path.get(path.size() - 1).label;
        }
        return title;
    }

    private static void promptName(Player viewer, PendingAction pending) {
        pending.stage = Stage.NAME;
        pending.expiresAt = System.currentTimeMillis() + PENDING_TIMEOUT_MS;
        PENDING.put(viewer.getUniqueId(), pending);
        viewer.closeInventory();
        viewer.sendMessage(ChatColor.YELLOW + "Enter a name for the new "
                + nbtEditTypes.typeName(pending.type) + " field.");
        viewer.sendMessage(ChatColor.GRAY + "Type " + ChatColor.WHITE + "cancel"
                + ChatColor.GRAY + " to abort.");
    }

    private static void promptValue(Player viewer, PendingAction pending) {
        pending.stage = Stage.VALUE;
        pending.expiresAt = System.currentTimeMillis() + PENDING_TIMEOUT_MS;
        PENDING.put(viewer.getUniqueId(), pending);
        viewer.closeInventory();

        if (pending.currentValue != null) {
            viewer.sendMessage(ChatColor.GRAY + "Current value: "
                    + ChatColor.WHITE + nbtEditFormat.displayValue(pending.currentValue));
        }
        viewer.sendMessage(ChatColor.YELLOW + valuePrompt(pending));
        viewer.sendMessage(ChatColor.GRAY + "Type " + ChatColor.WHITE + "cancel"
                + ChatColor.GRAY + " to abort.");
    }

    private static void promptConfirm(Player viewer, PendingAction pending) {
        pending.stage = Stage.CONFIRM;
        pending.expiresAt = System.currentTimeMillis() + PENDING_TIMEOUT_MS;
        PENDING.put(viewer.getUniqueId(), pending);
        viewer.closeInventory();

        viewer.sendMessage(ChatColor.RED + "Delete " + pending.label + "?");
        if (pending.currentValue != null) {
            viewer.sendMessage(ChatColor.GRAY + "Value: "
                    + ChatColor.WHITE + nbtEditFormat.displayValue(pending.currentValue));
        }
        viewer.sendMessage(ChatColor.YELLOW + "Type " + ChatColor.WHITE + "CONFIRM"
                + ChatColor.YELLOW + " to delete, or " + ChatColor.WHITE + "cancel"
                + ChatColor.YELLOW + " to abort.");
    }

    private static String valuePrompt(PendingAction pending) {
        String label = pending.label != null ? pending.label : "this value";
        if (pending.kind == ActionKind.REPLACE_ARRAY) {
            return "Enter comma-separated values for this " + nbtEditTypes.typeName(pending.type) + ".";
        }
        if (nbtEditData.isArrayType(pending.type)) {
            return "Enter comma-separated " + nbtEditTypes.typeName(pending.type) + " values for " + label + ".";
        }
        if (pending.type == NBTType.NBTTagString) {
            return "Enter the new string value for " + label + ".";
        }
        return "Enter a new " + nbtEditTypes.typeName(pending.type) + " value for " + label + ".";
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!PENDING.containsKey(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);
        String message = event.getMessage();
        JavaPlugin plugin = JavaPlugin.getPlugin(PlayerDataEdit.class);
        Bukkit.getScheduler().runTask(plugin, () -> handlePendingChat(player, message));
    }

    private static void handlePendingChat(Player viewer, String message) {
        PendingAction pending = PENDING.get(viewer.getUniqueId());
        if (pending == null || !viewer.isOnline()) {
            return;
        }
        if (!ensurePermission(viewer)) {
            PENDING.remove(viewer.getUniqueId());
            return;
        }

        if (System.currentTimeMillis() > pending.expiresAt) {
            PENDING.remove(viewer.getUniqueId());
            viewer.sendMessage(ChatColor.RED + "NBT edit timed out.");
            open(viewer, pending.view, pending.menuPath, pending.page);
            return;
        }

        if (message.equalsIgnoreCase("cancel")) {
            PENDING.remove(viewer.getUniqueId());
            viewer.sendMessage(ChatColor.YELLOW + "NBT edit cancelled.");
            open(viewer, pending.view, pending.menuPath, pending.page);
            return;
        }

        if (pending.stage == Stage.NAME) {
            String key = message.trim();
            if (key.isEmpty()) {
                viewer.sendMessage(ChatColor.RED + "Field name cannot be empty.");
                promptName(viewer, pending);
                return;
            }

            Node parent = null;
            try {
                parent = nbtEditData.resolve(pending.view.root, pending.menuPath);
            } catch (RuntimeException ignored) {
            }
            if (parent != null && parent.type == NBTType.NBTTagCompound
                    && parent.compound != null && parent.compound.hasTag(key)) {
                viewer.sendMessage(ChatColor.RED + "A field with that name already exists.");
                promptName(viewer, pending);
                return;
            }

            pending.key = key;
            pending.label = key;
            if (pending.type == NBTType.NBTTagCompound || pending.type == NBTType.NBTTagList) {
                applyPending(viewer, pending, null);
            } else {
                promptValue(viewer, pending);
            }
            return;
        }

        if (pending.stage == Stage.VALUE) {
            Object value;
            try {
                value = nbtEditParser.parseValue(pending.type, message);
            } catch (IllegalArgumentException e) {
                viewer.sendMessage(ChatColor.RED + e.getMessage());
                promptValue(viewer, pending);
                return;
            }
            applyPending(viewer, pending, value);
            return;
        }

        if (pending.stage == Stage.CONFIRM) {
            if (message.equalsIgnoreCase("confirm")) {
                applyPending(viewer, pending, null);
            } else {
                viewer.sendMessage(ChatColor.RED + "Type CONFIRM to delete, or cancel to abort.");
                promptConfirm(viewer, pending);
            }
        }
    }

    private static void applyPending(Player viewer, PendingAction pending, Object value) {
        PlayerDataEdit plugin = JavaPlugin.getPlugin(PlayerDataEdit.class);
        UUID viewerId = viewer.getUniqueId();
        if (!ensurePermission(viewer)) {
            PENDING.remove(viewerId);
            return;
        }

        Player target = Bukkit.getPlayer(pending.view.targetId);
        if (target != null) {
            try {
                target.saveData();
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Failed to save live player data for "
                        + pending.view.targetName + ": " + e.getMessage());
                viewer.sendMessage(ChatColor.RED + "Failed to update the live player data before editing.");
                PENDING.remove(viewerId);
                open(viewer, pending.view, pending.menuPath, pending.page);
                return;
            }
        }

        ReadWriteNBT workRoot;
        try {
            workRoot = nbtEditStorage.read(pending.view.dataFile);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("Failed to read player data for "
                    + pending.view.targetName + " before editing: " + e.getMessage());
            viewer.sendMessage(ChatColor.RED + "Failed to read the player data before editing.");
            PENDING.remove(viewerId);
            open(viewer, pending.view, pending.menuPath, pending.page);
            return;
        }

        try {
            nbtEditActions.apply(workRoot, pending, value);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Failed to apply NBT edit for "
                    + pending.view.targetName + ": " + e.getMessage());
            viewer.sendMessage(ChatColor.RED + "Failed to update NBT: " + e.getMessage());
            PENDING.remove(viewerId);
            open(viewer, pending.view, pending.menuPath, pending.page);
            return;
        }

        Path backup;
        try {
            backup = nbtEditStorage.writeWithBackup(pending.view.dataFile, workRoot, pending.view.targetId);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("Failed to write player data for "
                    + pending.view.targetName + ": " + e.getMessage());
            viewer.sendMessage(ChatColor.RED + "Failed to write the player data file.");
            PENDING.remove(viewerId);
            open(viewer, pending.view, pending.menuPath, pending.page);
            return;
        }

        pending.view.root = workRoot;
        plugin.getLogger().info("Saved NBT edit for " + pending.view.targetName
                + ". Backup: " + backup);

        Player online = Bukkit.getPlayer(pending.view.targetId);
        if (online != null) {
            try {
                online.loadData();
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Failed to reload live player data for "
                        + pending.view.targetName + ": " + e.getMessage());
                viewer.sendMessage(ChatColor.RED
                        + "Saved to disk, but the online player could not be reloaded.");
            }
        }

        PENDING.remove(viewerId);
        viewer.sendMessage(ChatColor.GREEN + "Saved NBT changes for " + pending.view.targetName + ".");
        open(viewer, pending.view, pending.menuPath, pending.page);
    }

    private static void handleMenuClick(Player viewer, MenuHolder holder, InventoryClickEvent event) {
        if (!ensurePermission(viewer)) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot >= 0 && slot < CONTENT_SLOTS) {
            Entry entry = holder.entryAt(slot);
            if (entry == null) {
                return;
            }

            if (event.isRightClick()) {
                PendingAction pending = PendingAction.delete(holder.view, holder.path, holder.page, entry);
                promptConfirm(viewer, pending);
                return;
            }

            if (!event.isLeftClick()) {
                return;
            }

            if (entry.container) {
                List<Step> newPath = new ArrayList<>(holder.path);
                newPath.add(entry.step);
                open(viewer, holder.view, newPath, 0);
            } else if (nbtEditData.isEditableType(entry.type)) {
                PendingAction pending = PendingAction.setValue(holder.view, holder.path, holder.page, entry);
                promptValue(viewer, pending);
            } else if (entry.type == NBTType.NBTTagList) {
                viewer.sendMessage(ChatColor.YELLOW
                        + "This list type is not supported for editing. Right-click to delete it.");
            }
            return;
        }

        if (slot == ACTION_SLOT) {
            handleActionButton(viewer, holder);
        } else if (slot == PREV_PAGE_SLOT) {
            open(viewer, holder.view, holder.path, holder.page - 1);
        } else if (slot == NEXT_PAGE_SLOT) {
            open(viewer, holder.view, holder.path, holder.page + 1);
        } else if (slot == BACK_SLOT) {
            openParent(viewer, holder.view, holder.path);
        } else if (slot == ROOT_SLOT && !holder.path.isEmpty()) {
            open(viewer, holder.view, Collections.emptyList(), 0);
        }
    }

    private static void handleActionButton(Player viewer, MenuHolder holder) {
        Node node;
        try {
            node = nbtEditData.resolve(holder.view.root, holder.path);
        } catch (RuntimeException e) {
            viewer.sendMessage(ChatColor.RED + "Failed to read NBT data at this path.");
            return;
        }
        if (node == null) {
            viewer.sendMessage(ChatColor.RED + "That NBT path is no longer available.");
            return;
        }

        if (node.type == NBTType.NBTTagCompound) {
            nbtTypeMenu.open(viewer, holder.view, holder.path, holder.page,
                    TypePurpose.FIELD, TYPE_MENU_CALLBACK);
        } else if (node.type == NBTType.NBTTagList) {
            if (node.list == null || node.list.getType() == NBTType.NBTTagEnd) {
                nbtTypeMenu.open(viewer, holder.view, holder.path, holder.page,
                        TypePurpose.EMPTY_LIST_ELEMENT, TYPE_MENU_CALLBACK);
            } else {
                startAddListElement(viewer, holder.view, holder.path, holder.page, node.list.getType());
            }
        } else if (nbtEditData.isArrayType(node.type)) {
            PendingAction pending = PendingAction.replaceArray(holder.view, holder.path, holder.page,
                    node.type, nbtEditFormat.formatArray(node.array));
            promptValue(viewer, pending);
        }
    }

    private static void handleTypeSelection(Player viewer, NbtView view, List<Step> path, int page,
                                            TypePurpose purpose, nbtEditTypes.TypeOption option) {
        if (!ensurePermission(viewer)) {
            return;
        }

        switch (purpose) {
            case FIELD:
                if (option.type == NBTType.NBTTagList) {
                    nbtTypeMenu.open(viewer, view, path, page, TypePurpose.NEW_LIST_FIELD, TYPE_MENU_CALLBACK);
                } else {
                    startAddField(viewer, view, path, page, option.type, null);
                }
                break;
            case NEW_LIST_FIELD:
                startAddField(viewer, view, path, page, NBTType.NBTTagList, option.type);
                break;
            case EMPTY_LIST_ELEMENT:
                startAddListElement(viewer, view, path, page, option.type);
                break;
            default:
                break;
        }
    }

    private static void startAddField(Player viewer, NbtView view, List<Step> path, int page,
                                      NBTType type, NBTType listElementType) {
        PendingAction pending = PendingAction.addField(view, path, page, type, listElementType);
        promptName(viewer, pending);
    }

    private static void startAddListElement(Player viewer, NbtView view, List<Step> path, int page,
                                            NBTType elementType) {
        PendingAction pending = PendingAction.addListElement(view, path, page, elementType);
        if (elementType == NBTType.NBTTagCompound) {
            applyPending(viewer, pending, null);
        } else {
            promptValue(viewer, pending);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        MenuHolder holder = MenuHolder.from(event.getInventory());
        if (holder != null) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player) {
                handleMenuClick((Player) event.getWhoClicked(), holder, event);
            }
            return;
        }

        nbtTypeMenu.Holder typeHolder = nbtTypeMenu.Holder.from(event.getInventory());
        if (typeHolder != null) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player) {
                nbtTypeMenu.handleClick((Player) event.getWhoClicked(), typeHolder, event);
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (MenuHolder.from(event.getInventory()) != null
                || nbtTypeMenu.Holder.from(event.getInventory()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        PENDING.remove(event.getPlayer().getUniqueId());
    }

    private static boolean ensurePermission(Player viewer) {
        if (viewer.hasPermission(PERMISSION)) {
            return true;
        }
        viewer.closeInventory();
        viewer.sendMessage(ChatColor.RED + "You do not have permission to open this menu.");
        return false;
    }

    private static final class MenuHolder implements InventoryHolder {

        private final NbtView view;
        private final List<Step> path;
        private final int page;
        private final List<Entry> entries;
        private Inventory menu;

        private MenuHolder(NbtView view, List<Step> path, int page, List<Entry> entries) {
            this.view = view;
            this.path = new ArrayList<>(path);
            this.page = page;
            this.entries = entries;
        }

        private static MenuHolder from(Inventory inventory) {
            return inventory != null && inventory.getHolder() instanceof MenuHolder
                    ? (MenuHolder) inventory.getHolder()
                    : null;
        }

        private void setMenu(Inventory menu) {
            this.menu = menu;
        }

        private Entry entryAt(int slot) {
            int index = page * CONTENT_SLOTS + slot;
            return slot >= 0 && slot < CONTENT_SLOTS && index < entries.size()
                    ? entries.get(index)
                    : null;
        }

        @Override
        public Inventory getInventory() {
            return menu;
        }
    }
}
