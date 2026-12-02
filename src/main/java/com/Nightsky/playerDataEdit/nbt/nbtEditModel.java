package com.Nightsky.playerDataEdit.nbt;

import de.tr7zw.nbtapi.NBTType;
import de.tr7zw.nbtapi.iface.ReadableNBTList;
import de.tr7zw.nbtapi.iface.ReadWriteNBT;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class nbtEditModel {

    private nbtEditModel() {
    }

    public enum ActionKind {
        SET_VALUE,
        DELETE,
        ADD_FIELD,
        ADD_LIST_ELEMENT,
        REPLACE_ARRAY
    }

    public enum Stage {
        NAME,
        VALUE,
        CONFIRM
    }

    public enum TypePurpose {
        FIELD,
        NEW_LIST_FIELD,
        EMPTY_LIST_ELEMENT
    }

    public static final class NbtView {

        public final UUID targetId;
        public final String targetName;
        public final int returnPage;
        public final Path dataFile;
        public ReadWriteNBT root;

        public NbtView(UUID targetId, String targetName, int returnPage, Path dataFile, ReadWriteNBT root) {
            this.targetId = targetId;
            this.targetName = targetName;
            this.returnPage = returnPage;
            this.dataFile = dataFile;
            this.root = root;
        }
    }

    public static final class Step {

        public final String key;
        public final int index;
        public final String label;

        public Step(String key, int index, String label) {
            this.key = key;
            this.index = index;
            this.label = label;
        }
    }

    public static final class Node {

        public final NBTType type;
        public final ReadWriteNBT compound;
        public final ReadableNBTList<?> list;
        public final Object array;

        public Node(NBTType type, ReadWriteNBT compound, ReadableNBTList<?> list, Object array) {
            this.type = type;
            this.compound = compound;
            this.list = list;
            this.array = array;
        }
    }

    public static final class Entry {

        public final String label;
        public final NBTType type;
        public final String value;
        public final Step step;
        public final boolean container;

        public Entry(String label, NBTType type, String value, Step step, boolean container) {
            this.label = label;
            this.type = type;
            this.value = value;
            this.step = step;
            this.container = container;
        }
    }

    public static final class PendingAction {

        public final ActionKind kind;
        public final NbtView view;
        public final List<Step> menuPath;
        public final int page;
        public final Step targetStep;
        public final NBTType type;
        public final NBTType listElementType;
        public final String currentValue;
        public String key;
        public String label;
        public Stage stage;
        public long expiresAt;

        private PendingAction(ActionKind kind, NbtView view, List<Step> menuPath, int page,
                              Step targetStep, NBTType type, NBTType listElementType,
                              String key, String label, String currentValue) {
            this.kind = kind;
            this.view = view;
            this.menuPath = new ArrayList<>(menuPath);
            this.page = page;
            this.targetStep = targetStep;
            this.type = type;
            this.listElementType = listElementType;
            this.key = key;
            this.label = label;
            this.currentValue = currentValue;
        }

        public static PendingAction setValue(NbtView view, List<Step> menuPath, int page, Entry entry) {
            return new PendingAction(ActionKind.SET_VALUE, view, menuPath, page,
                    entry.step, entry.type, null, null, entry.label, entry.value);
        }

        public static PendingAction delete(NbtView view, List<Step> menuPath, int page, Entry entry) {
            return new PendingAction(ActionKind.DELETE, view, menuPath, page,
                    entry.step, entry.type, null, null, entry.label, entry.value);
        }

        public static PendingAction addField(NbtView view, List<Step> menuPath, int page,
                                      NBTType type, NBTType listElementType) {
            return new PendingAction(ActionKind.ADD_FIELD, view, menuPath, page,
                    null, type, listElementType, null, null, null);
        }

        public static PendingAction addListElement(NbtView view, List<Step> menuPath, int page,
                                            NBTType elementType) {
            return new PendingAction(ActionKind.ADD_LIST_ELEMENT, view, menuPath, page,
                    null, elementType, null, null,
                    "the new " + nbtEditTypes.typeName(elementType) + " element", null);
        }

        public static PendingAction replaceArray(NbtView view, List<Step> menuPath, int page,
                                          NBTType type, String currentValue) {
            return new PendingAction(ActionKind.REPLACE_ARRAY, view, menuPath, page,
                    null, type, null, null, "this array", currentValue);
        }
    }
}
