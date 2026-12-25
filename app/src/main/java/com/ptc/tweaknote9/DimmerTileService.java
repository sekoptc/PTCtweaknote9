package com.ptc.tweaknote9;

import android.content.Intent;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Quick Settings Tile to toggle the black dimmer overlay in 1 tap.
 */
public class DimmerTileService extends TileService {

    @Override
    public void onStartListening() {
        super.onStartListening();
        syncTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        if (DimmerOverlayService.isRunning()) {
            DimmerOverlayService.stop(this);
        } else if (Settings.canDrawOverlays(this)) {
            DimmerOverlayService.start(this);
        } else {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivityAndCollapse(i);
        }
        syncTile();
    }

    private void syncTile() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean active = DimmerOverlayService.isRunning();
        tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(Lang.t("Lớp phủ đen", "Black Dimmer"));
        tile.updateTile();
    }
}
