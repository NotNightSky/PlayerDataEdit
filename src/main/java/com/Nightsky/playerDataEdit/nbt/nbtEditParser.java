package com.Nightsky.playerDataEdit.nbt;

import de.tr7zw.nbtapi.NBTType;

public final class nbtEditParser {

    private nbtEditParser() {
    }

    public static Object parseValue(NBTType type, String input) {
        switch (type) {
            case NBTTagString:
                return input;
            case NBTTagByte:
                return parseByte(input);
            case NBTTagShort:
                return parseShort(input);
            case NBTTagInt:
                return parseInt(input);
            case NBTTagLong:
                return parseLong(input);
            case NBTTagFloat:
                return parseFloat(input);
            case NBTTagDouble:
                return parseDouble(input);
            case NBTTagByteArray:
                return parseByteArray(input);
            case NBTTagIntArray:
                return parseIntArray(input);
            case NBTTagLongArray:
                return parseLongArray(input);
            default:
                throw new IllegalArgumentException("This field type cannot be edited with a text value.");
        }
    }

    private static byte parseByte(String input) {
        try {
            return Byte.parseByte(input.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid byte. Expected a number from -128 to 127.");
        }
    }

    private static short parseShort(String input) {
        try {
            return Short.parseShort(input.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid short. Expected a number from -32768 to 32767.");
        }
    }

    private static int parseInt(String input) {
        try {
            return Integer.parseInt(input.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid int. Expected a 32-bit whole number.");
        }
    }

    private static long parseLong(String input) {
        try {
            return Long.parseLong(input.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid long. Expected a 64-bit whole number.");
        }
    }

    private static float parseFloat(String input) {
        try {
            return Float.parseFloat(input.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid float. Expected a decimal number.");
        }
    }

    private static double parseDouble(String input) {
        try {
            return Double.parseDouble(input.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid double. Expected a decimal number.");
        }
    }

    private static byte[] parseByteArray(String input) {
        String[] parts = splitArrayValues(input);
        byte[] values = new byte[parts.length];
        try {
            for (int index = 0; index < parts.length; index++) {
                values[index] = Byte.parseByte(parts[index]);
            }
            return values;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid byte array. Use comma-separated numbers from -128 to 127.");
        }
    }

    private static int[] parseIntArray(String input) {
        String[] parts = splitArrayValues(input);
        int[] values = new int[parts.length];
        try {
            for (int index = 0; index < parts.length; index++) {
                values[index] = Integer.parseInt(parts[index]);
            }
            return values;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid int array. Use comma-separated 32-bit whole numbers.");
        }
    }

    private static long[] parseLongArray(String input) {
        String[] parts = splitArrayValues(input);
        long[] values = new long[parts.length];
        try {
            for (int index = 0; index < parts.length; index++) {
                values[index] = Long.parseLong(parts[index]);
            }
            return values;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid long array. Use comma-separated 64-bit whole numbers.");
        }
    }

    private static String[] splitArrayValues(String input) {
        String cleaned = input.trim();
        if (cleaned.startsWith("[")) {
            cleaned = cleaned.substring(1);
        }
        if (cleaned.endsWith("]")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1);
        }
        cleaned = cleaned.trim();
        if (cleaned.isEmpty()) {
            return new String[0];
        }
        return cleaned.split("[,\\s]+");
    }
}
