package poorcatgirl.fv.host.event;

/**
 * Client tick event fired twice per client tick: PRE before the tick logic and
 * POST after it finished. The host client dispatches this from its own tick
 * hook, and listeners registered through {@code Extension.registerEvent} are
 * invoked by reflection.
 */
public class ClientTickEvent {
    private final Phase phase;

    public ClientTickEvent(Phase phase) {
        this.phase = phase;
    }

    public Phase getPhase() {
        return this.phase;
    }

    public enum Phase {
        PRE,
        POST
    }
}
