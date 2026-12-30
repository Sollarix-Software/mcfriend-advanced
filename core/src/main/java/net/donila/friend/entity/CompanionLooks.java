package net.donila.friend.entity;

/** Wire and save limits are the same on every loader. */
public final class CompanionLooks {
    public static final int MAX_NAME = 24;
    public static final int SKINS = 6;
    private static final String[] SCARVES = {"red", "orange", "yellow", "lime", "cyan", "blue", "purple", "pink", "white", "black"};
    private boolean named;

    public void named(boolean value) { named = value; }
    public boolean named() { return named; }
    public static int scarfCount() { return SCARVES.length; }
    public static String scarf(int index) {
        return index >= 0 && index < SCARVES.length ? SCARVES[index] : "";
    }

    public static int scarfIndex(String color) {
        for (int i = 0; i < SCARVES.length; i++) if (SCARVES[i].equals(color)) return i;
        return -1;
    }

    public static boolean valid(String name, int skin, int scarf) {
        return scarf >= -1 && scarf < SCARVES.length && valid(name, skin);
    }

    public static String strip(String text) {
        int start = 0, end = text.length();
        while (start < end && Character.isWhitespace(text.charAt(start))) start++;
        while (end > start && Character.isWhitespace(text.charAt(end - 1))) end--;
        return text.substring(start, end);
    }

    public static boolean valid(String name, int skin) {
        return skin >= 0 && skin < SKINS && name != null
            && name.codePointCount(0, name.length()) <= MAX_NAME
            && name.codePoints().noneMatch(code -> Character.isISOControl(code)
                || Character.getType(code) == Character.FORMAT || Character.getType(code) == Character.SURROGATE
                || code == 0xa7);
    }

    public static int skin(int id) { return id >= 0 && id < SKINS ? id : -1; }
    public static int coat(int id) { return id >= 0 && id < 16 ? id : -1; }
    public static float tint(float channel) { return (channel * 3.0F + 1.0F) / 4.0F; }

    /** Apply the same three-parts-dye, one-part-white tint to packed channels. */
    public static int tintArgb(int argb, int dye) {
        return argb & 0xff000000
            | tinted(argb >>> 16, dye >>> 16) << 16
            | tinted(argb >>> 8, dye >>> 8) << 8
            | tinted(argb, dye);
    }

    private static int tinted(int color, int dye) {
        int multiplier = ((dye & 255) * 3 + 255) / 4;
        return (color & 255) * multiplier / 255;
    }
}
