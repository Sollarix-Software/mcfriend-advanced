package net.donila.friend.client.skills;

/** UVs for a left-aligned part of a sprite, in either a standalone texture or an atlas. */
record SkillSlice(double u0, double v0, double u1, double v1) {
    static SkillSlice standalone(int width, int height, int pixels) {
        return crop(0, 0, 1, 1, width, height, width, pixels, 0.5, true);
    }

    static SkillSlice atlas(float u0, float v0, float u1, float v1, int texWidth, int texHeight,
                            int width, int pixels) {
        return crop(u0, v0, u1, v1, texWidth, texHeight, width, pixels, 1.0 / 64, false);
    }

    private static SkillSlice crop(double u0, double v0, double u1, double v1, int texWidth, int texHeight,
                                   int width, int pixels, double inset, boolean insetCut) {
        double du = (u1 - u0) * inset / texWidth;
        double dv = (v1 - v0) * inset / texHeight;
        // An internal atlas cut is not a texture edge. Standalone images sample pixel centers.
        double right = pixels >= width ? u1 - du : u0 + (u1 - u0) * pixels / width - (insetCut ? du : 0);
        return new SkillSlice(u0 + du, v0 + dv, right, v1 - dv);
    }
}
