package dev.sighmonk.bosses.end.phases;

import java.util.List;

/**
 * A health phase of the fight. {@code startsAt} is the health fraction at which the phase begins:
 * the phases are listed from full health down, so the table reads top to bottom in fight order.
 */
public record DragonPhaseSpec(
        String id,
        double startsAt,
        DragonAttackType.School lead,
        String nameKey,
        String transitionMessageKey,
        double stanceRadius,
        double stanceHeight,
        double stanceSpeed,
        List<DragonAttackSpec> attacks) {

    public boolean hasSchool(DragonAttackType.School school) {
        return attacks.stream().anyMatch(attack -> attack.type().school() == school);
    }
}
