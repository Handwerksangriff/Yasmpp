package dev.thezexquex.yasmpp.message;

import org.spongepowered.configurate.NodePath;

public final class LanguagePaths {
    private LanguagePaths() {
    }

    /**
     * Parses a path into the language file as written in configurations, e.g. {@code event.goal.reward.homes-unlocked}.
     */
    public static NodePath parse(String dotted) {
        return NodePath.path((Object[]) dotted.split("\\."));
    }
}
