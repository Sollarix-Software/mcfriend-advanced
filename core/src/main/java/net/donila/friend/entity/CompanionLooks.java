package net.donila.friend.entity;

/** Wire and save limits are the same on every loader. */
public final class CompanionLooks {
    public static final int MAX_NAME = 24;
    public static final int SKINS = 6;
    private boolean named;
    private boolean chooseCoat;
    private int dyedAt = Integer.MIN_VALUE / 2;

    public void restore(boolean named, boolean pending) {
        this.named = named;
        this.chooseCoat = pending;
    }

    public void prepareNewCoat() { chooseCoat = true; }
    public boolean pendingCoat() { return chooseCoat; }
    public boolean named() { return named; }

    /** Only the first naming of a newly spawned, undyed companion rolls a coat. */
    public boolean acceptName(boolean customName, int coat) {
        boolean roll = !named && !customName && chooseCoat && coat < 0;
        chooseCoat = false;
        named = true;
        return roll;
    }

    public void dyed(int tick) { dyedAt = tick; }

    public float spin(int tick, float partialTick) {
        float elapsed = tick - dyedAt + partialTick;
        return elapsed >= 0.0F && elapsed < 18.0F ? 360.0F * elapsed / 18.0F : 0.0F;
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
