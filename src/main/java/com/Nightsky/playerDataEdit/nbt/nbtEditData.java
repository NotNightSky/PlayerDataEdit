package com.Nightsky.playerDataEdit.nbt;

import de.tr7zw.nbtapi.NBTType;
import de.tr7zw.nbtapi.iface.ReadableNBTList;
import de.tr7zw.nbtapi.iface.ReadWriteNBT;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Entry;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Node;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Step;

public final class nbtEditData {

    private nbtEditData() {
    }

    public static Node resolve(ReadWriteNBT root, List<Step> path) {
        if (root == null) {
            return null;
        }

        Node current = new Node(NBTType.NBTTagCompound, root, null, null);
        for (Step step : path) {
            if (current.type == NBTType.NBTTagCompound) {
                if (step.key == null) {
                    return null;
                }
                NBTType childType = current.compound.getType(step.key);
                if (childType == NBTType.NBTTagCompound) {
                    ReadWriteNBT child = current.compound.getCompound(step.key);
                    if (child == null) {
                        return null;
                    }
                    current = new Node(NBTType.NBTTagCompound, child, null, null);
                } else if (childType == NBTType.NBTTagList) {
                    NBTType elementType = current.compound.getListType(step.key);
                    if (elementType == null || elementType == NBTType.NBTTagEnd) {
                        current = new Node(NBTType.NBTTagList, null, null, null);
                    } else {
                        ReadableNBTList<?> list = getList(current.compound, step.key);
                        if (list == null) {
                            return null;
                        }
                        current = new Node(NBTType.NBTTagList, null, list, null);
                    }
                } else if (isArrayType(childType)) {
                    Object array = getArray(current.compound, step.key, childType);
                    if (array == null) {
                        return null;
                    }
                    current = new Node(childType, null, null, array);
                } else {
                    return null;
                }
            } else if (current.type == NBTType.NBTTagList) {
                if (current.list == null || step.index < 0 || step.index >= current.list.size()) {
                    return null;
                }
                NBTType elementType = current.list.getType();
                Object element = current.list.get(step.index);
                if (elementType == NBTType.NBTTagCompound && element instanceof ReadWriteNBT) {
                    current = new Node(NBTType.NBTTagCompound, (ReadWriteNBT) element, null, null);
                } else if (isArrayType(elementType) && element != null) {
                    current = new Node(elementType, null, null, element);
                } else {
                    return null;
                }
            } else {
                return null;
            }
        }
        return current;
    }

    public static List<Entry> buildEntries(Node node) {
        List<Entry> entries = new ArrayList<>();
        if (node.type == NBTType.NBTTagCompound && node.compound != null) {
            Set<String> keys = node.compound.getKeys();
            List<String> sortedKeys = new ArrayList<>(keys);
            Collections.sort(sortedKeys);

            for (String key : sortedKeys) {
                NBTType type = node.compound.getType(key);
                if (type == null) {
                    continue;
                }
                String value = formatValue(node.compound, key, type);
                boolean container = isContainer(node.compound, key, type);
                entries.add(new Entry(key, type, value, new Step(key, -1, key), container));
            }
        } else if (node.type == NBTType.NBTTagList && node.list != null) {
            NBTType elementType = node.list.getType();
            for (int index = 0; index < node.list.size(); index++) {
                Object element = node.list.get(index);
                String label = "[" + index + "]";
                String value = formatListElement(element);
                boolean container = (elementType == NBTType.NBTTagCompound && element instanceof ReadWriteNBT)
                        || (isArrayType(elementType) && element != null);
                entries.add(new Entry(label, elementType, value, new Step(null, index, label), container));
            }
        } else if (isArrayType(node.type) && node.array != null) {
            NBTType elementType = arrayElementType(node.type);
            int length = arrayLength(node.array);
            for (int index = 0; index < length; index++) {
                String label = "[" + index + "]";
                String value = nbtEditFormat.formatArrayElement(node.array, index);
                entries.add(new Entry(label, elementType, value, new Step(null, index, label), false));
            }
        }
        return entries;
    }

    private static boolean isContainer(ReadWriteNBT nbt, String key, NBTType type) {
        if (type == NBTType.NBTTagCompound || isArrayType(type)) {
            return true;
        }
        if (type != NBTType.NBTTagList) {
            return false;
        }
        NBTType elementType = nbt.getListType(key);
        return elementType == null
                || elementType == NBTType.NBTTagEnd
                || getList(nbt, key) != null;
    }

    static String formatValue(ReadWriteNBT nbt, String key, NBTType type) {
        switch (type) {
            case NBTTagString:
                return nbtEditFormat.safe(nbt.getString(key));
            case NBTTagByte:
                return String.valueOf(nbt.getByte(key));
            case NBTTagShort:
                return String.valueOf(nbt.getShort(key));
            case NBTTagInt:
                return String.valueOf(nbt.getInteger(key));
            case NBTTagLong:
                return String.valueOf(nbt.getLong(key));
            case NBTTagFloat:
                return String.valueOf(nbt.getFloat(key));
            case NBTTagDouble:
                return String.valueOf(nbt.getDouble(key));
            case NBTTagByteArray:
                return nbtEditFormat.formatByteArray(nbt.getByteArray(key));
            case NBTTagIntArray:
                return nbtEditFormat.formatIntArray(nbt.getIntArray(key));
            case NBTTagLongArray:
                return nbtEditFormat.formatLongArray(nbt.getLongArray(key));
            case NBTTagCompound:
                ReadWriteNBT compound = nbt.getCompound(key);
                return compound != null ? nbtEditFormat.safe(compound.toString()) : "{}";
            case NBTTagList:
                NBTType elementType = nbt.getListType(key);
                if (elementType == null || elementType == NBTType.NBTTagEnd) {
                    return "[]";
                }
                ReadableNBTList<?> list = getList(nbt, key);
                return list != null ? nbtEditFormat.safe(list.toString()) : "<unsupported list>";
            default:
                return "";
        }
    }

    static String formatListElement(Object element) {
        if (element == null) {
            return "";
        }
        if (element instanceof byte[]) {
            return Arrays.toString((byte[]) element);
        }
        if (element instanceof int[]) {
            return Arrays.toString((int[]) element);
        }
        if (element instanceof long[]) {
            return Arrays.toString((long[]) element);
        }
        return nbtEditFormat.safe(String.valueOf(element));
    }

    public static boolean isArrayType(NBTType type) {
        return type == NBTType.NBTTagByteArray
                || type == NBTType.NBTTagIntArray
                || type == NBTType.NBTTagLongArray;
    }

    public static boolean isEditableType(NBTType type) {
        return type == NBTType.NBTTagString
                || type == NBTType.NBTTagByte
                || type == NBTType.NBTTagShort
                || type == NBTType.NBTTagInt
                || type == NBTType.NBTTagLong
                || type == NBTType.NBTTagFloat
                || type == NBTType.NBTTagDouble;
    }

    static Object getArray(ReadWriteNBT nbt, String key, NBTType type) {
        switch (type) {
            case NBTTagByteArray:
                return nbt.getByteArray(key);
            case NBTTagIntArray:
                return nbt.getIntArray(key);
            case NBTTagLongArray:
                return nbt.getLongArray(key);
            default:
                return null;
        }
    }

    static int arrayLength(Object array) {
        if (array instanceof byte[]) {
            return ((byte[]) array).length;
        }
        if (array instanceof int[]) {
            return ((int[]) array).length;
        }
        if (array instanceof long[]) {
            return ((long[]) array).length;
        }
        return 0;
    }

    static NBTType arrayElementType(NBTType type) {
        switch (type) {
            case NBTTagByteArray:
                return NBTType.NBTTagByte;
            case NBTTagIntArray:
                return NBTType.NBTTagInt;
            case NBTTagLongArray:
                return NBTType.NBTTagLong;
            default:
                return type;
        }
    }

    static ReadableNBTList<?> getList(ReadWriteNBT nbt, String key) {
        NBTType elementType = nbt.getListType(key);
        if (elementType == null || elementType == NBTType.NBTTagEnd) {
            return null;
        }

        switch (elementType) {
            case NBTTagCompound:
                return nbt.getCompoundList(key);
            case NBTTagString:
                return nbt.getStringList(key);
            case NBTTagInt:
                return nbt.getIntegerList(key);
            case NBTTagIntArray:
                return nbt.getIntArrayList(key);
            case NBTTagFloat:
                return nbt.getFloatList(key);
            case NBTTagDouble:
                return nbt.getDoubleList(key);
            case NBTTagLong:
                return nbt.getLongList(key);
            default:
                return null;
        }
    }

    static Node requireNode(ReadWriteNBT root, List<Step> path) {
        Node node = resolve(root, path);
        if (node == null) {
            throw new IllegalStateException("The NBT path is no longer available.");
        }
        return node;
    }
}
