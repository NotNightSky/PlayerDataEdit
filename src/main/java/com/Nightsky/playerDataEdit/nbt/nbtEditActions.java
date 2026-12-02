package com.Nightsky.playerDataEdit.nbt;

import de.tr7zw.nbtapi.NBT;
import de.tr7zw.nbtapi.NBTType;
import de.tr7zw.nbtapi.iface.ReadableNBTList;
import de.tr7zw.nbtapi.iface.ReadWriteNBT;
import de.tr7zw.nbtapi.iface.ReadWriteNBTCompoundList;
import de.tr7zw.nbtapi.iface.ReadWriteNBTList;

import java.util.List;

import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Node;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.PendingAction;
import static com.Nightsky.playerDataEdit.nbt.nbtEditModel.Step;

public final class nbtEditActions {

    private nbtEditActions() {
    }

    public static void apply(ReadWriteNBT root, PendingAction pending, Object value) {
        switch (pending.kind) {
            case SET_VALUE:
                applySetValue(root, pending, value);
                break;
            case DELETE:
                applyDelete(root, pending);
                break;
            case ADD_FIELD:
                applyAddField(root, pending, value);
                break;
            case ADD_LIST_ELEMENT:
                applyAddListElement(root, pending, value);
                break;
            case REPLACE_ARRAY:
                applyReplaceArray(root, pending, value);
                break;
            default:
                throw new IllegalStateException("Unknown edit action.");
        }
    }

    private static void applySetValue(ReadWriteNBT root, PendingAction pending, Object value) {
        Node node = nbtEditData.requireNode(root, pending.menuPath);
        if (node.type == NBTType.NBTTagCompound) {
            if (pending.targetStep == null || pending.targetStep.key == null) {
                throw new IllegalStateException("The selected field is no longer available.");
            }
            setCompoundValue(node.compound, pending.targetStep.key, pending.type, value);
            return;
        }
        if (node.type == NBTType.NBTTagList) {
            if (node.list == null || pending.targetStep == null
                    || pending.targetStep.index < 0 || pending.targetStep.index >= node.list.size()) {
                throw new IllegalStateException("The selected list element is no longer available.");
            }
            setListValue(node.list, pending.type, pending.targetStep.index, value);
            return;
        }
        if (nbtEditData.isArrayType(node.type) && node.array != null) {
            if (pending.targetStep == null
                    || pending.targetStep.index < 0
                    || pending.targetStep.index >= nbtEditData.arrayLength(node.array)) {
                throw new IllegalStateException("The selected array element is no longer available.");
            }
            Object newArray = replaceArrayElement(node.array, pending.targetStep.index, value);
            setArrayAtPath(root, pending.menuPath, node.type, newArray);
            return;
        }
        throw new IllegalStateException("This value cannot be edited directly.");
    }

    private static void applyDelete(ReadWriteNBT root, PendingAction pending) {
        Node node = nbtEditData.requireNode(root, pending.menuPath);
        if (pending.targetStep == null) {
            throw new IllegalStateException("The selected value is no longer available.");
        }
        if (node.type == NBTType.NBTTagCompound) {
            if (pending.targetStep.key == null) {
                throw new IllegalStateException("The selected field is no longer available.");
            }
            node.compound.removeKey(pending.targetStep.key);
            return;
        }
        if (node.type == NBTType.NBTTagList) {
            if (node.list == null || pending.targetStep.index < 0
                    || pending.targetStep.index >= node.list.size()) {
                throw new IllegalStateException("The selected list element is no longer available.");
            }
            removeListElement(node.list, pending.targetStep.index);
            return;
        }
        if (nbtEditData.isArrayType(node.type) && node.array != null) {
            if (pending.targetStep.index < 0
                    || pending.targetStep.index >= nbtEditData.arrayLength(node.array)) {
                throw new IllegalStateException("The selected array element is no longer available.");
            }
            Object newArray = removeArrayElement(node.array, pending.targetStep.index);
            setArrayAtPath(root, pending.menuPath, node.type, newArray);
            return;
        }
        throw new IllegalStateException("This value cannot be deleted directly.");
    }

    private static void applyAddField(ReadWriteNBT root, PendingAction pending, Object value) {
        Node parent = nbtEditData.requireNode(root, pending.menuPath);
        if (parent.type != NBTType.NBTTagCompound || parent.compound == null) {
            throw new IllegalStateException("The parent compound is no longer available.");
        }
        if (pending.key == null || pending.key.isEmpty()) {
            throw new IllegalStateException("The new field name is invalid.");
        }
        if (parent.compound.hasTag(pending.key)) {
            throw new IllegalStateException("A field with that name already exists.");
        }

        if (pending.type == NBTType.NBTTagCompound) {
            parent.compound.getOrCreateCompound(pending.key);
        } else if (pending.type == NBTType.NBTTagList) {
            if (pending.listElementType == null) {
                throw new IllegalStateException("No list element type was selected.");
            }
            createTypedList(parent.compound, pending.key, pending.listElementType);
        } else {
            setCompoundValue(parent.compound, pending.key, pending.type, value);
        }
    }

    private static void applyAddListElement(ReadWriteNBT root, PendingAction pending, Object value) {
        Node node = nbtEditData.requireNode(root, pending.menuPath);
        if (node.type != NBTType.NBTTagList) {
            throw new IllegalStateException("This list is no longer available.");
        }

        if (node.list == null) {
            createListAtPath(root, pending.menuPath, pending.type, value);
            return;
        }

        if (pending.type == NBTType.NBTTagCompound) {
            if (!(node.list instanceof ReadWriteNBTCompoundList)) {
                throw new IllegalStateException("This list cannot hold compound elements.");
            }
            addCompoundElement((ReadWriteNBTCompoundList) node.list);
            return;
        }
        addListValue(node.list, pending.type, value);
    }

    private static void applyReplaceArray(ReadWriteNBT root, PendingAction pending, Object value) {
        Node node = nbtEditData.requireNode(root, pending.menuPath);
        if (!nbtEditData.isArrayType(node.type) || node.array == null) {
            throw new IllegalStateException("This array is no longer available.");
        }
        setArrayAtPath(root, pending.menuPath, node.type, value);
    }

    private static void setCompoundValue(ReadWriteNBT compound, String key, NBTType type, Object value) {
        switch (type) {
            case NBTTagString:
                compound.setString(key, (String) value);
                break;
            case NBTTagByte:
                compound.setByte(key, ((Number) value).byteValue());
                break;
            case NBTTagShort:
                compound.setShort(key, ((Number) value).shortValue());
                break;
            case NBTTagInt:
                compound.setInteger(key, ((Number) value).intValue());
                break;
            case NBTTagLong:
                compound.setLong(key, ((Number) value).longValue());
                break;
            case NBTTagFloat:
                compound.setFloat(key, ((Number) value).floatValue());
                break;
            case NBTTagDouble:
                compound.setDouble(key, ((Number) value).doubleValue());
                break;
            case NBTTagByteArray:
                compound.setByteArray(key, (byte[]) value);
                break;
            case NBTTagIntArray:
                compound.setIntArray(key, (int[]) value);
                break;
            case NBTTagLongArray:
                compound.setLongArray(key, (long[]) value);
                break;
            default:
                throw new IllegalArgumentException("Cannot set a " + nbtEditTypes.typeName(type) + " value directly.");
        }
    }

    private static void removeListElement(ReadableNBTList<?> list, int index) {
        if (list instanceof ReadWriteNBTCompoundList) {
            ((ReadWriteNBTCompoundList) list).remove(index);
            return;
        }
        if (list instanceof ReadWriteNBTList) {
            ((ReadWriteNBTList<?>) list).remove(index);
            return;
        }
        throw new IllegalArgumentException("This list cannot be edited.");
    }

    @SuppressWarnings("unchecked")
    private static void setListValue(ReadableNBTList<?> list, NBTType type, int index, Object value) {
        if (!(list instanceof ReadWriteNBTList)) {
            throw new IllegalArgumentException("This list cannot be edited.");
        }
        switch (type) {
            case NBTTagString:
                ((ReadWriteNBTList<String>) list).set(index, (String) value);
                break;
            case NBTTagInt:
                ((ReadWriteNBTList<Integer>) list).set(index, ((Number) value).intValue());
                break;
            case NBTTagFloat:
                ((ReadWriteNBTList<Float>) list).set(index, ((Number) value).floatValue());
                break;
            case NBTTagDouble:
                ((ReadWriteNBTList<Double>) list).set(index, ((Number) value).doubleValue());
                break;
            case NBTTagLong:
                ((ReadWriteNBTList<Long>) list).set(index, ((Number) value).longValue());
                break;
            case NBTTagIntArray:
                ((ReadWriteNBTList<int[]>) list).set(index, (int[]) value);
                break;
            default:
                throw new IllegalArgumentException("Cannot set a " + nbtEditTypes.typeName(type) + " list element.");
        }
    }

    @SuppressWarnings("unchecked")
    private static void addListValue(ReadableNBTList<?> list, NBTType type, Object value) {
        if (!(list instanceof ReadWriteNBTList)) {
            throw new IllegalArgumentException("This list cannot be edited.");
        }
        switch (type) {
            case NBTTagString:
                ((ReadWriteNBTList<String>) list).add((String) value);
                break;
            case NBTTagInt:
                ((ReadWriteNBTList<Integer>) list).add(((Number) value).intValue());
                break;
            case NBTTagFloat:
                ((ReadWriteNBTList<Float>) list).add(((Number) value).floatValue());
                break;
            case NBTTagDouble:
                ((ReadWriteNBTList<Double>) list).add(((Number) value).doubleValue());
                break;
            case NBTTagLong:
                ((ReadWriteNBTList<Long>) list).add(((Number) value).longValue());
                break;
            case NBTTagIntArray:
                ((ReadWriteNBTList<int[]>) list).add((int[]) value);
                break;
            default:
                throw new IllegalArgumentException("Cannot add a " + nbtEditTypes.typeName(type) + " list element.");
        }
    }

    private static void addCompoundElement(ReadWriteNBTCompoundList list) {
        list.addCompound(NBT.createNBTObject());
    }

    private static void createTypedList(ReadWriteNBT compound, String key, NBTType elementType) {
        if (elementType == null) {
            throw new IllegalArgumentException("No list element type was selected.");
        }

        compound.removeKey(key);
        switch (elementType) {
            case NBTTagString: {
                ReadWriteNBTList<String> list = compound.getStringList(key);
                list.add("");
                list.remove(0);
                return;
            }
            case NBTTagInt: {
                ReadWriteNBTList<Integer> list = compound.getIntegerList(key);
                list.add(0);
                list.remove(0);
                return;
            }
            case NBTTagIntArray: {
                ReadWriteNBTList<int[]> list = compound.getIntArrayList(key);
                list.add(new int[0]);
                list.remove(0);
                return;
            }
            case NBTTagFloat: {
                ReadWriteNBTList<Float> list = compound.getFloatList(key);
                list.add(0F);
                list.remove(0);
                return;
            }
            case NBTTagDouble: {
                ReadWriteNBTList<Double> list = compound.getDoubleList(key);
                list.add(0D);
                list.remove(0);
                return;
            }
            case NBTTagLong: {
                ReadWriteNBTList<Long> list = compound.getLongList(key);
                list.add(0L);
                list.remove(0);
                return;
            }
            case NBTTagCompound: {
                ReadWriteNBTCompoundList list = compound.getCompoundList(key);
                list.addCompound(NBT.createNBTObject());
                list.remove(0);
                return;
            }
            default:
                throw new IllegalArgumentException("Lists of " + nbtEditTypes.typeName(elementType) + " are not supported.");
        }
    }

    private static void setArrayAtPath(ReadWriteNBT root, List<Step> path, NBTType type, Object array) {
        if (path.isEmpty()) {
            throw new IllegalStateException("The array path is invalid.");
        }
        Step last = path.get(path.size() - 1);
        Node parent = nbtEditData.resolve(root, path.subList(0, path.size() - 1));
        if (parent == null) {
            throw new IllegalStateException("The parent of this array is no longer available.");
        }

        if (parent.type == NBTType.NBTTagCompound && last.key != null) {
            setCompoundValue(parent.compound, last.key, type, array);
            return;
        }
        if (parent.type == NBTType.NBTTagList && parent.list != null && last.index >= 0) {
            setListValue(parent.list, type, last.index, array);
            return;
        }
        throw new IllegalStateException("This array cannot be updated.");
    }

    private static void createListAtPath(ReadWriteNBT root, List<Step> path, NBTType elementType, Object value) {
        if (path.isEmpty()) {
            throw new IllegalStateException("The list path is invalid.");
        }
        Step last = path.get(path.size() - 1);
        Node parent = nbtEditData.resolve(root, path.subList(0, path.size() - 1));
        if (parent == null || parent.type != NBTType.NBTTagCompound || last.key == null) {
            throw new IllegalStateException("This empty list cannot be edited.");
        }

        ReadableNBTList<?> list = createTypedListAndGet(parent.compound, last.key, elementType);
        if (elementType == NBTType.NBTTagCompound) {
            if (!(list instanceof ReadWriteNBTCompoundList)) {
                throw new IllegalStateException("This list cannot hold compound elements.");
            }
            addCompoundElement((ReadWriteNBTCompoundList) list);
            return;
        }
        addListValue(list, elementType, value);
    }

    private static ReadableNBTList<?> createTypedListAndGet(ReadWriteNBT compound, String key, NBTType elementType) {
        if (elementType == null) {
            throw new IllegalArgumentException("No list element type was selected.");
        }

        compound.removeKey(key);
        switch (elementType) {
            case NBTTagString:
                return compound.getStringList(key);
            case NBTTagInt:
                return compound.getIntegerList(key);
            case NBTTagIntArray:
                return compound.getIntArrayList(key);
            case NBTTagFloat:
                return compound.getFloatList(key);
            case NBTTagDouble:
                return compound.getDoubleList(key);
            case NBTTagLong:
                return compound.getLongList(key);
            case NBTTagCompound:
                return compound.getCompoundList(key);
            default:
                throw new IllegalArgumentException("Lists of " + nbtEditTypes.typeName(elementType) + " are not supported.");
        }
    }

    private static Object replaceArrayElement(Object array, int index, Object value) {
        if (array instanceof byte[]) {
            byte[] old = (byte[]) array;
            if (index < 0 || index >= old.length) {
                throw new IllegalStateException("The selected array element is no longer available.");
            }
            byte[] copy = old.clone();
            copy[index] = ((Number) value).byteValue();
            return copy;
        }
        if (array instanceof int[]) {
            int[] old = (int[]) array;
            if (index < 0 || index >= old.length) {
                throw new IllegalStateException("The selected array element is no longer available.");
            }
            int[] copy = old.clone();
            copy[index] = ((Number) value).intValue();
            return copy;
        }
        if (array instanceof long[]) {
            long[] old = (long[]) array;
            if (index < 0 || index >= old.length) {
                throw new IllegalStateException("The selected array element is no longer available.");
            }
            long[] copy = old.clone();
            copy[index] = ((Number) value).longValue();
            return copy;
        }
        throw new IllegalStateException("This array type is not supported.");
    }

    private static Object removeArrayElement(Object array, int index) {
        if (array instanceof byte[]) {
            byte[] old = (byte[]) array;
            if (index < 0 || index >= old.length) {
                throw new IllegalStateException("The selected array element is no longer available.");
            }
            byte[] copy = new byte[old.length - 1];
            System.arraycopy(old, 0, copy, 0, index);
            System.arraycopy(old, index + 1, copy, index, old.length - index - 1);
            return copy;
        }
        if (array instanceof int[]) {
            int[] old = (int[]) array;
            if (index < 0 || index >= old.length) {
                throw new IllegalStateException("The selected array element is no longer available.");
            }
            int[] copy = new int[old.length - 1];
            System.arraycopy(old, 0, copy, 0, index);
            System.arraycopy(old, index + 1, copy, index, old.length - index - 1);
            return copy;
        }
        if (array instanceof long[]) {
            long[] old = (long[]) array;
            if (index < 0 || index >= old.length) {
                throw new IllegalStateException("The selected array element is no longer available.");
            }
            long[] copy = new long[old.length - 1];
            System.arraycopy(old, 0, copy, 0, index);
            System.arraycopy(old, index + 1, copy, index, old.length - index - 1);
            return copy;
        }
        throw new IllegalStateException("This array type is not supported.");
    }
}
