package com.privacyshield.pro;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

public class ShieldReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (intent == null) return;
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            if (Prefs.isAutoBoot(ctx) && Prefs.isActive(ctx) && Settings.canDrawOverlays(ctx)) {
                ShieldService.send(ctx, ShieldService.CMD_START);
            }
        }
    }
}
