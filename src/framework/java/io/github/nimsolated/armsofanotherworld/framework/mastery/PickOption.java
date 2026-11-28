package io.github.nimsolated.armsofanotherworld.framework.mastery;

import java.util.Optional;

/** The two options of a mastery pick. The ids are what travels in messages, so they never change. */
public enum PickOption {
    A(0),
    B(1);

    private final int id;

    PickOption(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }

    /** Empty for an id this version does not know, so a message from a newer or a broken client is ignored. */
    public static Optional<PickOption> byId(int id) {
        for (PickOption option : values()) {
            if (option.id == id) {
                return Optional.of(option);
            }
        }
        return Optional.empty();
    }

    /** Empty for text that is not an option, so stored data that was edited by hand loads as no pick. */
    public static Optional<PickOption> byName(String name) {
        for (PickOption option : values()) {
            if (option.name().equals(name)) {
                return Optional.of(option);
            }
        }
        return Optional.empty();
    }
}
