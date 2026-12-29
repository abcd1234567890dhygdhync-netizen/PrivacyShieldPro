package com.privacyshield.pro;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ActionReceiver extends BroadcastReceiver {
    public static final String ACTION_PAUSE = "com.privacyshield.pro.ACTION_PAUSE";
    public static final String ACTION_PANIC = "com.privacyshield.pro.ACTION_PANIC";
    public static final String ACTION_STOP = "com.privacyshield.pro.ACTION_STOP";

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String act = intent.getAction();
        if (ACTION_PAUSE.equals(act)) {
            ShieldService.send(ctx, ShieldService.CMD_TOGGLE_PAUSE);
        } else if (ACTION_PANIC.equals(act)) {
            ShieldService.send(ctx, ShieldService.CMD_TOGGLE_PANIC);
        } else if (ACTION_STOP.equals(act)) {
            ShieldService.send(ctx, ShieldService.CMD_STOP);
        }
    }
}
