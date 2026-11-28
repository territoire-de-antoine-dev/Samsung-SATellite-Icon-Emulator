package fr.territoire.satvisual;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

public final class DetailSettingReceiver extends BroadcastReceiver {
    static final int[] LEVELS = {R.id.detail_level0, R.id.detail_level1, R.id.detail_level2,
            R.id.detail_level3, R.id.detail_level4};
    private static final int[] FAMILIES = {R.id.detail_samsung, R.id.detail_vzw, R.id.detail_chn};

    static RemoteViews panel(Context ctx) {
        VisualConfig cfg = VisualConfig.read(ctx);
        RemoteViews panel = new RemoteViews(ctx.getPackageName(), R.layout.samsung_tile_detail);
        if (Build.VERSION.SDK_INT < 31) return panel;
        panel.setRadioGroupChecked(R.id.detail_families, FAMILIES[cfg.family]);
        panel.setRadioGroupChecked(R.id.detail_levels, LEVELS[cfg.level]);
        for (int i = 0; i < FAMILIES.length; i++)
            panel.setOnClickPendingIntent(FAMILIES[i], action(ctx, "family", i, false));
        for (int i = 0; i < LEVELS.length; i++)
            panel.setOnClickPendingIntent(LEVELS[i], action(ctx, "level", i, false));
        panel.setCompoundButtonChecked(R.id.detail_sat, cfg.alwaysShowSat);
        panel.setOnCheckedChangeResponse(R.id.detail_sat, RemoteViews.RemoteResponse.fromPendingIntent(
                action(ctx, "sat", 0, true)));
        return panel;
    }

    private static PendingIntent action(Context ctx, String setting, int value, boolean checkedResponse) {
        Intent intent = new Intent(ctx, DetailSettingReceiver.class).setAction(setting)
                .putExtra("value", value).addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        return PendingIntent.getBroadcast(ctx, value, intent,
                checkedResponse ? PendingIntent.FLAG_MUTABLE : PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void onReceive(Context context, Intent intent) {
        VisualConfig cfg = VisualConfig.read(context);
        int value = intent.getIntExtra("value", -1);
        if ("family".equals(intent.getAction()) && value >= 0 && value < FAMILIES.length) {
            cfg.family = value;
        } else if ("level".equals(intent.getAction()) && value >= 0 && value < LEVELS.length) {
            cfg.level = value;
        } else if ("sat".equals(intent.getAction()) && intent.hasExtra(RemoteViews.EXTRA_CHECKED)) {
            cfg.alwaysShowSat = intent.getBooleanExtra(RemoteViews.EXTRA_CHECKED, false);
        } else return;
        cfg.apply(context);
    }
}
