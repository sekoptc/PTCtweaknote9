package com.ptc.tweaknote9;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Quick Settings Tile to toggle Anti-Thermal Brightness Guard in 1 tap.
 */
public class GuardTileService extends TileService {

    @Override
    public void onStartListening() {
        super.onStartListening();
        syncTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        if (BrightnessGuardService.isRunning()) {
            BrightnessGuardService.stop(this);
        } else {
            BrightnessGuardService.start(this);
        }
        syncTile();
    }

    private void syncTile() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean active = BrightnessGuardService.isRunning();
        tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(Lang.t("Khóa sáng Note9", "Brightness Guard"));
        tile.updateTile();
    }
}
