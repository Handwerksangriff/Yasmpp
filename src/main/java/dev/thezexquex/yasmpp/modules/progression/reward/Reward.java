package dev.thezexquex.yasmpp.modules.progression.reward;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.thezexquex.yasmpp.YasmpPlugin;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Something that happens once a progress reaches a certain value. Rewards are global and never bound to a single player.
 * <p>
 * All methods must be called on the main thread.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = GameSettingReward.class, name = "game-setting"),
        @JsonSubTypes.Type(value = BroadcastReward.class, name = "broadcast"),
        @JsonSubTypes.Type(value = CommandReward.class, name = "command"),
        @JsonSubTypes.Type(value = ItemReward.class, name = "item"),
        @JsonSubTypes.Type(value = RecipeReward.class, name = "recipe")
})
public interface Reward {

    /**
     * Grants the reward once, when it is reached.
     *
     * @param placeholders describing what has been reached, e.g. the goal name
     */
    void grant(YasmpPlugin plugin, TagResolver placeholders);

    /**
     * Checks the configuration when it is loaded, so that mistakes show up before the reward is granted.
     *
     * @throws IllegalArgumentException describing what is wrong
     */
    default void validate() {
    }

    /**
     * Restores what the reward unlocked and is not saved on its own, e.g. a recipe after a restart.
     * Called on every load for rewards that were granted before, so it must not repeat one-time effects.
     */
    default void restore(YasmpPlugin plugin) {
    }

    /**
     * Takes back what the reward unlocked, when its progress is reset. One-time effects such as messages stay.
     */
    default void revoke(YasmpPlugin plugin) {
    }
}
