package dev.thezexquex.yasmpp.modules.speaker;

import org.jetbrains.annotations.Nullable;

/**
 * A speaker as stored in the database.
 *
 * @param playlist id of the playlist in speakers.yml, null if none is assigned
 */
public record SpeakerData(long id, String world, double x, double y, double z, float yaw, @Nullable String playlist) {
}
