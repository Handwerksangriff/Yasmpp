package dev.thezexquex.yasmpp.modules.progression.reward;

import dev.thezexquex.yasmpp.YasmpPlugin;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Changes a setting of the {@link dev.thezexquex.yasmpp.gamesettings.GameSettingRegistry}, e.g. to unlock homes.
 *
 * @param setting the id of the game setting
 * @param value   the new value, parsed like in {@code /gamesettings}
 */
public record GameSettingReward(String setting, String value) implements Reward {

    @Override
    public void grant(YasmpPlugin plugin, TagResolver placeholders) {
        var gameSetting = plugin.gameSettingRegistry().get(setting);
        if (gameSetting.isEmpty()) {
            YasmpPlugin.LOGGER.warning("Can not grant reward, unknown game setting '" + setting + "'");
            return;
        }
        try {
            gameSetting.get().setValueFromString(value);
        } catch (IllegalArgumentException e) {
            YasmpPlugin.LOGGER.warning("Can not grant reward, invalid value '" + value + "' for game setting '" + setting + "'");
            return;
        }
        plugin.configuration().save();
    }

    /**
     * Restores the default value of the setting.
     */
    @Override
    public void revoke(YasmpPlugin plugin) {
        plugin.gameSettingRegistry().get(setting).ifPresent(gameSetting -> {
            gameSetting.resetToDefault();
            plugin.configuration().save();
        });
    }
}
