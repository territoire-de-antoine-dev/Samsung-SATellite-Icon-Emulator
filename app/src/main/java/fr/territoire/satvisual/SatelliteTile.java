package fr.territoire.satvisual;

import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.drawable.Icon;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public final class SatelliteTile extends TileService implements SharedPreferences.OnSharedPreferenceChangeListener {
    private Resources systemUiResources;
    private int previousState = -1;
    private int previousIcon;
    private String previousSubtitle;

    private int iconId(VisualConfig cfg) {
        String name = !cfg.enabled ? "stat_sys_sos_satellite_null_vzw" :
                cfg.alwaysShowSat ? "stat_sys_sos_satellite_vzw_2" : "stat_sys_sos_satellite_vzw_0";
        try {
            if (systemUiResources == null)
                systemUiResources = getPackageManager().getResourcesForApplication("com.android.systemui");
            return systemUiResources.getIdentifier(name, "drawable", "com.android.systemui");
        } catch (PackageManager.NameNotFoundException ignored) {
            return 0;
        }
    }
    // One UI calls these TileService extensions through its own framework.
    public CharSequence semGetDetailViewTitle() { return getString(R.string.tile_label); }
    public android.content.Intent semGetSettingsIntent() { return new android.content.Intent(this, MainActivity.class); }
    public boolean semIsToggleButtonExists() { return true; }
    public boolean semIsToggleButtonChecked() { return VisualConfig.read(this).enabled; }
    public void semSetToggleButtonChecked(boolean checked) {
        VisualConfig cfg = VisualConfig.read(this);
        if (cfg.enabled == checked) return;
        cfg.enabled = checked;
        cfg.apply(this);
    }

    public android.widget.RemoteViews semGetDetailView() {
        return DetailSettingReceiver.panel(this);
    }

    @Override public void onStartListening() {
        super.onStartListening();
        previousState = -1;
        VisualConfig.preferences(this).registerOnSharedPreferenceChangeListener(this);
        render();
    }

    @Override public void onStopListening() {
        VisualConfig.preferences(this).unregisterOnSharedPreferenceChangeListener(this);
        super.onStopListening();
    }

    @Override public void onClick() {
        super.onClick();
        VisualConfig cfg = VisualConfig.read(this);
        cfg.enabled = !cfg.enabled;
        cfg.apply(this);
        render();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
        render();
    }

    private void render() {
        Tile tile = getQsTile();
        if (tile == null) return;
        VisualConfig cfg = VisualConfig.read(this);
        int state = cfg.enabled ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE;
        int icon = iconId(cfg);
        String family = getResources().getStringArray(R.array.icon_families)[cfg.family];
        String subtitle = getString(R.string.tile_summary, family, cfg.level);
        if (state == previousState && icon == previousIcon && subtitle.equals(previousSubtitle)) return;
        tile.setState(state);
        tile.setIcon(icon == 0 ? Icon.createWithResource(this, R.drawable.qs_satellite)
                : Icon.createWithResource("com.android.systemui", icon));
        tile.setSubtitle(subtitle);
        tile.updateTile();
        previousState = state;
        previousIcon = icon;
        previousSubtitle = subtitle;
    }
}
