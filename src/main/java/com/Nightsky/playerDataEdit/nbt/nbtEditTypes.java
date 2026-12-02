package com.Nightsky.playerDataEdit.nbt;

import de.tr7zw.nbtapi.NBTType;

public final class nbtEditTypes {

    private nbtEditTypes() {
    }

    public static final class TypeOption {

        public final NBTType type;
        public final String name;
        public final String modernMaterial;
        public final String legacyMaterial;
        public final String description;

        private TypeOption(NBTType type, String name, String modernMaterial, String legacyMaterial,
                           String description) {
            this.type = type;
            this.name = name;
            this.modernMaterial = modernMaterial;
            this.legacyMaterial = legacyMaterial;
            this.description = description;
        }
    }

    public static final TypeOption[] FIELD_TYPES = {
            new TypeOption(NBTType.NBTTagByte, "Byte", "SLIME_BALL", "SLIME_BALL",
                    "A whole number from -128 to 127."),
            new TypeOption(NBTType.NBTTagShort, "Short", "CLAY_BALL", "CLAY_BALL",
                    "A whole number from -32768 to 32767."),
            new TypeOption(NBTType.NBTTagInt, "Int", "SUGAR", "SUGAR",
                    "A 32-bit whole number."),
            new TypeOption(NBTType.NBTTagLong, "Long", "GOLD_NUGGET", "GOLD_NUGGET",
                    "A 64-bit whole number."),
            new TypeOption(NBTType.NBTTagFloat, "Float", "FEATHER", "FEATHER",
                    "A 32-bit decimal number."),
            new TypeOption(NBTType.NBTTagDouble, "Double", "FLINT", "FLINT",
                    "A 64-bit decimal number."),
            new TypeOption(NBTType.NBTTagString, "String", "PAPER", "PAPER",
                    "A line of text."),
            new TypeOption(NBTType.NBTTagByteArray, "Byte Array", "PRISMARINE_CRYSTALS", "PRISMARINE_CRYSTALS",
                    "A list of byte values."),
            new TypeOption(NBTType.NBTTagIntArray, "Int Array", "GLOWSTONE_DUST", "GLOWSTONE_DUST",
                    "A list of int values."),
            new TypeOption(NBTType.NBTTagLongArray, "Long Array", "BLAZE_POWDER", "BLAZE_POWDER",
                    "A list of long values."),
            new TypeOption(NBTType.NBTTagCompound, "Compound", "CHEST", "CHEST",
                    "A nested compound. Add fields inside it next."),
            new TypeOption(NBTType.NBTTagList, "List", "BOOK", "BOOK",
                    "A list of values. Choose the element type next.")
    };

    public static final TypeOption[] LIST_ELEMENT_TYPES = {
            new TypeOption(NBTType.NBTTagString, "String", "PAPER", "PAPER",
                    "A line of text."),
            new TypeOption(NBTType.NBTTagInt, "Int", "SUGAR", "SUGAR",
                    "A 32-bit whole number."),
            new TypeOption(NBTType.NBTTagIntArray, "Int Array", "GLOWSTONE_DUST", "GLOWSTONE_DUST",
                    "A list of int values."),
            new TypeOption(NBTType.NBTTagCompound, "Compound", "CHEST", "CHEST",
                    "A nested compound element."),
            new TypeOption(NBTType.NBTTagFloat, "Float", "FEATHER", "FEATHER",
                    "A 32-bit decimal number."),
            new TypeOption(NBTType.NBTTagDouble, "Double", "FLINT", "FLINT",
                    "A 64-bit decimal number."),
            new TypeOption(NBTType.NBTTagLong, "Long", "GOLD_NUGGET", "GOLD_NUGGET",
                    "A 64-bit whole number.")
    };

    public static String typeName(NBTType type) {
        for (TypeOption option : FIELD_TYPES) {
            if (option.type == type) {
                return option.name;
            }
        }
        return type != null ? type.name() : "Unknown";
    }
}
