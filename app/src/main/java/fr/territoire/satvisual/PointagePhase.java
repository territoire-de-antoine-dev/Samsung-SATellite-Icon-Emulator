package fr.territoire.satvisual;

/** Chooses the displayed level from the state actually shown by Pointage 2.8. */
final class PointagePhase {
    private long animationStart = -1;

    void update(String state, long now) {
        if ("Recherche du satellite…".equals(state) || "Connexion en cours…".equals(state)) {
            if (animationStart < 0) animationStart = now;
        } else {
            animationStart = -1;
        }
    }

    int level(int percent, long now) {
        if (animationStart >= 0) return (int) (((now - animationStart) / 500) % 2);
        return (percent + 24) / 25;
    }
}
