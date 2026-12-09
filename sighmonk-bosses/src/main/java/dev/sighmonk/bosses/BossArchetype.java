package dev.sighmonk.bosses;

/**
 * The four boss archetypes mirror the player roles: tanky melee, mobile ranger, ranged mage and
 * a summoner. The id is also the asset stem for the GeckoLib model, animation file and texture.
 */
public enum BossArchetype {
    MELEE("green_boss"),
    RANGER("blue_boss"),
    MAGE("red_boss"),
    SUMMONER("purple_boss");

    private final String id;

    BossArchetype(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
