package net.sonion.antiview;

/**
 * The /roll, wait for world switch, /is state machine. Ticked once per client tick.
 * "world" is the local player object: Minecraft creates a new one on every world switch.
 */
public final class Sequencer {
    public enum Action { NONE, SEND_ROLL, SEND_RETURN, ROLL_FAILED, RETURN_FAILED, DONE }
    public enum State { IDLE, WAIT_ROLL, SETTLE, WAIT_RETURN }

    public int settleTicks, cooldownTicks;
    private int cooldown;
    private final int rearmTicks, rollTimeout, returnTimeout, returnRetries;
    private State state = State.IDLE;
    private Object start;
    private int handled, lowerTicks, timer, stable, retries;

    public Sequencer(int settleTicks, int rearmTicks, int rollTimeout, int returnTimeout, int returnRetries) {
        this.settleTicks = settleTicks;
        this.rearmTicks = rearmTicks;
        this.rollTimeout = rollTimeout;
        this.returnTimeout = returnTimeout;
        this.returnRetries = returnRetries;
    }

    /** Forget everything (left the server). */
    public void reset() { abort(); handled = 0; lowerTicks = 0; }

    public State state() { return state; }
    public int cooldownLeft() { return cooldown; }

    /** A one-off notification such as a chat message. */
    public Action pulse(Object world) {
        if (state != State.IDLE || world == null || cooldown > 0) return Action.NONE;
        handled = Math.max(handled, 1); // the sidebar may report the same viewer next
        return begin(world);
    }

    private Action begin(Object world) {
        state = State.WAIT_ROLL;
        start = world;
        timer = 0;
        cooldown = cooldownTicks;
        return Action.SEND_ROLL;
    }

    /** Stop the running sequence without firing again for the same viewers. */
    public void abort() { state = State.IDLE; start = null; }

    public Action tick(int spectators, Object world) {
        if (cooldown > 0) cooldown--;
        if (state == State.IDLE) return idle(spectators, world);
        timer++;
        switch (state) {
            case WAIT_ROLL -> {
                if (world != null && world != start) {
                    state = State.SETTLE;
                    start = world;
                    stable = 0;
                    timer = 0;
                } else if (timer >= rollTimeout) {
                    abort();
                    return Action.ROLL_FAILED;
                }
            }
            case SETTLE -> {
                if (world == null || world != start) {
                    start = world;
                    stable = 0;
                } else if (++stable >= settleTicks) {
                    state = State.WAIT_RETURN;
                    timer = 0;
                    retries = 0;
                    return Action.SEND_RETURN;
                }
                if (timer >= rollTimeout) {
                    abort();
                    return Action.ROLL_FAILED;
                }
            }
            case WAIT_RETURN -> {
                if (world != null && world != start) {
                    abort();
                    lowerTicks = 0;
                    return Action.DONE;
                }
                if (timer >= returnTimeout) {
                    if (world != null && retries < returnRetries) {
                        retries++;
                        timer = 0;
                        return Action.SEND_RETURN;
                    }
                    abort();
                    return Action.RETURN_FAILED;
                }
            }
            default -> { }
        }
        return Action.NONE;
    }

    private Action idle(int spectators, Object world) {
        if (world == null || spectators < 0) {
            lowerTicks = 0;
        } else if (spectators > handled) {
            // Someone new started viewing: fire immediately.
            if (cooldown > 0) return Action.NONE; // fires when the cooldown ends, if still viewed
            handled = spectators;
            lowerTicks = 0;
            return begin(world);
        } else if (spectators < handled) {
            // Wait a few ticks so a scoreboard redraw is not mistaken for a viewer leaving.
            if (++lowerTicks >= rearmTicks) {
                handled = spectators;
                lowerTicks = 0;
            }
        } else {
            lowerTicks = 0;
        }
        return Action.NONE;
    }
}
