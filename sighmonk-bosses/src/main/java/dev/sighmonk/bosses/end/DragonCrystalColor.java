package dev.sighmonk.bosses.end;

import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

public enum DragonCrystalColor {
    RED("red", 0xFFFF5A5A, new float[] {1.0F, 0.25F, 0.22F}),
    GREEN("green", 0xFF63E07A, new float[] {0.3F, 0.9F, 0.35F}),
    BLUE("blue", 0xFF5CA8FF, new float[] {0.25F, 0.55F, 1.0F}),
    PURPLE("purple", 0xFFC46BFF, new float[] {0.72F, 0.35F, 1.0F});

    private final String id;
    private final int tint;
    private final float[] beamColor;
    private final DustParticleOptions dust;

    DragonCrystalColor(String id, int tint, float[] beamColor) {
        this.id = id;
        this.tint = tint;
        this.beamColor = beamColor;
        this.dust = new DustParticleOptions(new Vector3f(beamColor[0], beamColor[1], beamColor[2]), 0.9F);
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

    public DustParticleOptions dust() {
        return dust;
    }

    public String itemId() {
        return "dragon_crystal_" + id;
    }
}
