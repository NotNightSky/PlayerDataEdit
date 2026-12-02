package com.Nightsky.playerDataEdit.nbt;

import com.Nightsky.playerDataEdit.utils.CompatItems;
import de.tr7zw.nbtapi.NBTType;
import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Entry;

public final class nbtEditItems {

    private nbtEditItems() {
    }

    public static ItemStack createEntryItem(Entry entry) {
        ItemStack item;
        if (entry.type == NBTType.NBTTagCompound) {
            item = CompatItems.create("CHEST", "CHEST");
        } else if (entry.type == NBTType.NBTTagList) {
            item = CompatItems.create("BOOK", "BOOK");
        } else {
            item = CompatItems.create("PAPER", "PAPER");
        }

        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName((entry.container ? ChatColor.AQUA : ChatColor.WHITE) + entry.label);

        List<String> lore = new ArrayList<>();
        for (String line : nbtEditFormat.wrapValue(entry.value)) {
            lore.add(ChatColor.GRAY + line);
        }
        if (entry.container) {
            lore.add(ChatColor.DARK_GRAY + "Left-click to view");
        } else if (nbtEditData.isEditableType(entry.type)) {
            lore.add(ChatColor.DARK_GRAY + "Left-click to edit");
        } else if (entry.type == NBTType.NBTTagList) {
            lore.add(ChatColor.DARK_GRAY + "Unsupported list type");
        }
        lore.add(ChatColor.DARK_GRAY + "Right-click to delete");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createNavButton(String name, boolean available) {
        ItemStack dye = CompatItems.createStatusDye(available);
        ItemMeta meta = dye.getItemMeta();
        meta.setDisplayName(available ? ChatColor.GREEN + name : ChatColor.GRAY + name);
        dye.setItemMeta(meta);
        return dye;
    }

    public static ItemStack createButton(String modernName, String legacyName, String name, String description) {
        ItemStack item = CompatItems.create(modernName, legacyName);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GREEN + name);
        meta.setLore(Collections.singletonList(ChatColor.GRAY + description));
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createEmptyItem(NBTType type) {
        ItemStack item = CompatItems.create("PAPER", "PAPER");
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.GRAY + "Empty");
        meta.setLore(Collections.singletonList(ChatColor.DARK_GRAY
                + (type == NBTType.NBTTagList ? "No elements to display." : "No fields to display.")));
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createTypeItem(nbtEditTypes.TypeOption option) {
        ItemStack item = CompatItems.create(option.modernMaterial, option.legacyMaterial);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + option.name);
        meta.setLore(Arrays.asList(
                ChatColor.GRAY + option.description,
                ChatColor.DARK_GRAY + "Click to select"));
        item.setItemMeta(meta);
        return item;
    }
}
