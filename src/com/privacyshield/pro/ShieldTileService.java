package com.privacyshield.pro;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class ShieldTileService extends TileService {
    public static void requestUpdate(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                TileService.requestListeningState(ctx, new ComponentName(ctx, ShieldTileService.class));
            } catch (Throwable ignored) {}
        }
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        Tile t = getQsTile();
        if (t == null) return;
        boolean on = Prefs.isActive(this) && !Prefs.isPaused(this) && !Prefs.isPanic(this);
        t.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.setLabel(getString(R.string.tile_shield));
        t.updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        if (!Settings.canDrawOverlays(this)) {
            openApp();
            return;
        }
        if (Prefs.isActive(this) && !Prefs.isPaused(this)) {
            ShieldService.send(this, ShieldService.CMD_STOP);
        } else {
            ShieldService.send(this, ShieldService.CMD_START);
        }
        onStartListening();
    }

    private void openApp() {
        Intent i = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE));
        } else {
            startActivityAndCollapse(i);
        }
    }
}
