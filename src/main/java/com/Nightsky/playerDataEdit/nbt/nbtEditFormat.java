package com.Nightsky.playerDataEdit.nbt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class nbtEditFormat {

    static final int MAX_LORE_LINE_LENGTH = 50;
    static final int MAX_VALUE_LINES = 9;
    static final int MAX_PROMPT_VALUE_LENGTH = 120;

    private nbtEditFormat() {
    }

    static List<String> wrapValue(String value) {
        String normalized = value == null
                ? ""
                : value.replace('\r', ' ').replace('\n', ' ').replace('§', '&');
        List<String> lines = new ArrayList<>();

        if (normalized.isEmpty()) {
            lines.add("");
            return lines;
        }

        for (int start = 0; start < normalized.length() && lines.size() < MAX_VALUE_LINES;
             start += MAX_LORE_LINE_LENGTH) {
            int end = Math.min(normalized.length(), start + MAX_LORE_LINE_LENGTH);
            if (lines.size() == MAX_VALUE_LINES - 1 && end < normalized.length()) {
                lines.add(normalized.substring(start, Math.max(start, end - 3)) + "...");
                break;
            }
            lines.add(normalized.substring(start, end));
        }
        return lines;
    }

    public static String formatArray(Object array) {
        if (array instanceof byte[]) {
            return Arrays.toString((byte[]) array);
        }
        if (array instanceof int[]) {
            return Arrays.toString((int[]) array);
        }
        if (array instanceof long[]) {
            return Arrays.toString((long[]) array);
        }
        return "";
    }

    static String formatArrayElement(Object array, int index) {
        if (array instanceof byte[]) {
            return String.valueOf(((byte[]) array)[index]);
        }
        if (array instanceof int[]) {
            return String.valueOf(((int[]) array)[index]);
        }
        if (array instanceof long[]) {
            return String.valueOf(((long[]) array)[index]);
        }
        return "";
    }

    static String formatByteArray(byte[] value) {
        return value != null ? Arrays.toString(value) : "";
    }

    static String formatIntArray(int[] value) {
        return value != null ? Arrays.toString(value) : "";
    }

    static String formatLongArray(long[] value) {
        return value != null ? Arrays.toString(value) : "";
    }

    static String safe(String value) {
        return value != null ? value : "";
    }

    public static String displayValue(String value) {
        String normalized = value == null
                ? ""
                : value.replace('\r', ' ').replace('\n', ' ').replace('§', '&');
        if (normalized.length() > MAX_PROMPT_VALUE_LENGTH) {
            return normalized.substring(0, MAX_PROMPT_VALUE_LENGTH - 3) + "...";
        }
        return normalized;
    }
}
