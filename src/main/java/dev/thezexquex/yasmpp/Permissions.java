package dev.thezexquex.yasmpp;

import java.util.List;

public class Permissions {
    public static final String CHAT_VIOLATION_NOTIFY = "yasmpp.chat.filter.notify";
    public static final String CHAT_VIOLATION_BYPASS = "yasmpp.chat.filter.bypass";
    // Command permissions, not part of ALL_PERMISSIONS like the other command permissions
    public static final String SPEAKER_MANAGE = "yasmpp.command.speaker";
    public static final String PLAYLIST_MANAGE = "yasmpp.command.playlist";

    public static final List<String> ALL_PERMISSIONS = List.of(
            CHAT_VIOLATION_NOTIFY,
            CHAT_VIOLATION_BYPASS
    );
}
