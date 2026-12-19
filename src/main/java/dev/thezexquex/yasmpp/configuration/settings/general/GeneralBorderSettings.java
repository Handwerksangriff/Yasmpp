package dev.thezexquex.yasmpp.configuration.settings.general;

public class GeneralBorderSettings {
    private int borderDiameterLobbyPhase = 20;
    private int borderDiameterGamePhase = 50000;
    // Set by global goals to grow the border, 0 if none was reached
    private int borderDiameterUnlocked = 0;

    public int borderDiameterLobbyPhase() {
        return borderDiameterLobbyPhase;
    }

    public int borderDiameterGamePhase() {
        return borderDiameterGamePhase;
    }

    public int borderDiameterUnlocked() {
        return borderDiameterUnlocked;
    }

    /**
     * @return the diameter during the game: the one unlocked by goals if set, otherwise the one the game starts with.
     * -1 for no border.
     */
    public int effectiveBorderDiameterGamePhase() {
        return borderDiameterUnlocked > 0 ? borderDiameterUnlocked : borderDiameterGamePhase;
    }

    public void setBorderDiameterLobbyPhase(int borderDiameterLobbyPhase) {
        this.borderDiameterLobbyPhase = borderDiameterLobbyPhase;
    }

    public void setBorderDiameterGamePhase(int borderDiameterGamePhase) {
        this.borderDiameterGamePhase = borderDiameterGamePhase;
    }

    public void setBorderDiameterUnlocked(int borderDiameterUnlocked) {
        this.borderDiameterUnlocked = borderDiameterUnlocked;
    }
}
