package dev.thezexquex.yasmpp.modules.progression.reward;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.thezexquex.yasmpp.YasmpPlugin;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Something that happens once a progress reaches a certain value. Rewards are global and never bound to a single player.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = GameSettingReward.class, name = "game-setting"),
        @JsonSubTypes.Type(value = BroadcastReward.class, name = "broadcast"),
        @JsonSubTypes.Type(value = CommandReward.class, name = "command")
})
public interface Reward {

    /**
     * Must be called on the main thread.
     *
     * @param placeholders describing what has been reached, e.g. the goal name
     */
    void grant(YasmpPlugin plugin, TagResolver placeholders);
}
