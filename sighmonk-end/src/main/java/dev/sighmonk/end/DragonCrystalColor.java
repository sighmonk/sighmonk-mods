package dev.sighmonk.end;

public enum DragonCrystalColor {
    RED("red", 0xFFFF5A5A, new float[] {1.0F, 0.25F, 0.22F}),
    GREEN("green", 0xFF63E07A, new float[] {0.3F, 0.9F, 0.35F}),
    BLUE("blue", 0xFF5CA8FF, new float[] {0.25F, 0.55F, 1.0F}),
    PURPLE("purple", 0xFFC46BFF, new float[] {0.72F, 0.35F, 1.0F});

    private final String id;
    private final int tint;
    private final float[] beamColor;

    DragonCrystalColor(String id, int tint, float[] beamColor) {
        this.id = id;
        this.tint = tint;
        this.beamColor = beamColor;
    }

    public String id() {
        return id;
    }

    public int tint() {
        return tint;
    }

    public float[] beamColor() {
        return beamColor.clone();
    }

    public String itemId() {
        return "dragon_crystal_" + id;
    }
}
