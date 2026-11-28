package fr.territoire.satvisual;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;

public final class TileSettingsActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle(R.string.tile_label);
        setFinishOnTouchOutside(true);
        ScrollView scroll = new ScrollView(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        panel.setPadding(pad, pad / 2, pad, pad);
        panel.addView(new SatelliteControls(this));
        Button done = new Button(this, null, android.R.attr.borderlessButtonStyle);
        done.setText(R.string.tile_done);
        done.setOnClickListener(v -> finish());
        panel.addView(done);
        scroll.addView(panel);
        setContentView(scroll);
    }
}
