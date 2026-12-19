package dev.thezexquex.yasmpp.configuration.settings;

public class TeleportSettings {
    private int teleportPrice = 3;
    private boolean cancelOnMove = true;
    private boolean permissionBypassesCoolDown = false;

    public boolean cancelOnMove() {
        return cancelOnMove;
    }

    public boolean permissionBypassesCoolDown() {
        return permissionBypassesCoolDown;
    }

    public void setCancelOnMove(boolean cancelOnMove) {
        this.cancelOnMove = cancelOnMove;
    }

    public void setPermissionBypassesCoolDown(boolean permissionBypassesCoolDown) {
        this.permissionBypassesCoolDown = permissionBypassesCoolDown;
    }

    public int teleportPrice() {
        return teleportPrice;
    }
}
