package fr.territoire.satvisual;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

/** The same controls are mounted in the full app and the tile's compact panel. */
public final class SatelliteControls extends LinearLayout implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final Spinner family;
    private final TextView strength;
    private final SeekBar slider;
    private final Switch sat;

    public SatelliteControls(Context context) {
        super(context);
        setOrientation(VERTICAL);
        inflate(context, R.layout.satellite_controls, this);
        family = findViewById(R.id.family);
        slider = findViewById(R.id.signal_level);
        strength = findViewById(R.id.signal_label);
        sat = findViewById(R.id.always_sat_switch);
        refresh();
        family.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View item, int pos, long id) {
                VisualConfig cfg = VisualConfig.read(context);
                if (pos == cfg.family || pos != family.getSelectedItemPosition()) return;
                cfg.family = pos;
                cfg.apply(context);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int level, boolean fromUser) {
                if (!fromUser) return;
                VisualConfig cfg = VisualConfig.read(context);
                cfg.level = level;
                cfg.apply(context);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        sat.setOnCheckedChangeListener((button, checked) -> {
            VisualConfig cfg = VisualConfig.read(context);
            if (checked == cfg.alwaysShowSat) return;
            cfg.alwaysShowSat = checked;
            cfg.apply(context);
        });
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        VisualConfig.preferences(getContext()).registerOnSharedPreferenceChangeListener(this);
        refresh();
    }

    @Override protected void onDetachedFromWindow() {
        VisualConfig.preferences(getContext()).unregisterOnSharedPreferenceChangeListener(this);
        super.onDetachedFromWindow();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences prefs, String key) { refresh(); }

    private void refresh() {
        VisualConfig cfg = VisualConfig.read(getContext());
        if (family.getSelectedItemPosition() != cfg.family) family.setSelection(cfg.family);
        slider.setProgress(cfg.level);
        strength.setText(getContext().getString(R.string.level_label, cfg.level));
        sat.setChecked(cfg.alwaysShowSat);
    }
}
