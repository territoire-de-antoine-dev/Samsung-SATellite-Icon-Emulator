package fr.territoire.satvisual;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.content.SharedPreferences;
import android.app.StatusBarManager;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

/**
 * V2 native-icon controller. The phone's actual network/satellite status is never modified.
 */
public final class MainActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private Switch toggle;
    private Spinner modes;
    private TextView resourceInfo;

    private int dp(int p) { return (int)(p * getResources().getDisplayMetrics().density + .5f); }

    private TextView label(String value,int sp,boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(Color.WHITE);
        if (bold) t.setTypeface(null,1);
        return t;
    }

    private void gap(LinearLayout container,int p) {
        container.addView(new View(this),new LinearLayout.LayoutParams(-1,dp(p)));
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        VisualConfig cfg = VisualConfig.read(this);
        getWindow().setStatusBarColor(Color.rgb(11,20,34));
        getWindow().setNavigationBarColor(Color.rgb(11,20,34));

        ScrollView scroller = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22),dp(24),dp(22),dp(32));
        page.setBackgroundColor(Color.rgb(11,20,34));
        scroller.addView(page);
        setContentView(scroller);

        page.addView(label(getString(R.string.title),27,true));
        TextView kicker = label(getString(R.string.kicker),12,false);
        kicker.setTextColor(Color.rgb(102,195,239));
        page.addView(kicker);
        gap(page,20);

        TextView explanation = label(
            getString(R.string.explanation),16,false);
        explanation.setTextColor(Color.rgb(207,223,235));
        page.addView(explanation);
        gap(page,14);
        TextView warning=label(getString(R.string.warning),12,true);
        warning.setTextColor(Color.rgb(255,193,108));
        page.addView(warning);
        gap(page,25);

        toggle=new Switch(this);
        toggle.setText(R.string.toggle);
        toggle.setTextSize(16);
        toggle.setTextColor(Color.WHITE);
        toggle.setChecked(cfg.enabled);
        toggle.setOnCheckedChangeListener((v, enabled)->{
            VisualConfig latest = VisualConfig.read(this);
            if (enabled == latest.enabled) return;
            latest.enabled=enabled;
            latest.apply(this);
        });
        page.addView(toggle);

        gap(page,16);
        page.addView(new SatelliteControls(this));
        gap(page,23);
        page.addView(label(getString(R.string.profile_label),15,true));
        modes=new Spinner(this);
        String[] names = getResources().getStringArray(R.array.simulation_modes);
        modes.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));
        modes.setSelection(cfg.mode);
        modes.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> v,View item,int idx,long id) {
                VisualConfig latest = VisualConfig.read(MainActivity.this);
                if (latest.mode != idx && modes.getSelectedItemPosition() == idx) {
                    latest.mode=idx;
                    latest.apply(MainActivity.this);
                }
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> v) {}
        });
        page.addView(modes);
        gap(page,16);

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            Button addTile = new Button(this);
            addTile.setText(R.string.tile_add);
            addTile.setOnClickListener(v -> requestTile());
            page.addView(addTile);
        }
        Button apply=new Button(this);
        apply.setText(R.string.refresh);
        apply.setOnClickListener(v->VisualConfig.read(this).broadcast(this));
        page.addView(apply);
        Button restart = new Button(this);
        restart.setText(R.string.restart_systemui);
        restart.setOnClickListener(v -> restartSystemUi(restart));
        page.addView(restart);
        gap(page,12);
        resourceInfo=label("",13,false);
        resourceInfo.setTextColor(Color.rgb(164,207,236));
        page.addView(resourceInfo);
        Button inspect=new Button(this);
        inspect.setText(R.string.check_resources);
        inspect.setOnClickListener(v->inspectResources());
        page.addView(inspect);
        inspectResources();

        gap(page,22);
        TextView help=label(
            getString(R.string.help),13,false);
        help.setTextColor(Color.rgb(163,182,207));
        page.addView(help);
    }

    @Override protected void onResume() {
        super.onResume();
        VisualConfig.read(this).broadcast(this);
    }

    @Override protected void onStart() {
        super.onStart();
        VisualConfig.preferences(this).registerOnSharedPreferenceChangeListener(this);
        onSharedPreferenceChanged(VisualConfig.preferences(this), null);
    }

    @Override protected void onStop() {
        VisualConfig.preferences(this).unregisterOnSharedPreferenceChangeListener(this);
        super.onStop();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
        VisualConfig latest = VisualConfig.read(this);
        toggle.setChecked(latest.enabled);
        if (modes.getSelectedItemPosition() != latest.mode) modes.setSelection(latest.mode);
        if (key == null || "family".equals(key)) inspectResources();
    }

    private void requestTile() {
        StatusBarManager bar = getSystemService(StatusBarManager.class);
        bar.requestAddTileService(new android.content.ComponentName(this, SatelliteTile.class),
                getString(R.string.tile_label), android.graphics.drawable.Icon.createWithResource(this, R.drawable.qs_satellite),
                getMainExecutor(), result -> {
                    if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                        android.widget.Toast.makeText(this, R.string.tile_already, android.widget.Toast.LENGTH_SHORT).show();
                    } else if (result != StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED
                            && result != StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED) {
                        android.widget.Toast.makeText(this, R.string.tile_add_failed, android.widget.Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void restartSystemUi(Button button) {
        button.setEnabled(false);
        Intent request = new Intent(VisualConfig.RESTART).setPackage("com.android.systemui")
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        sendOrderedBroadcast(request, null, new android.content.BroadcastReceiver() {
            @Override public void onReceive(android.content.Context context, Intent intent) {
                if (getResultCode() == RESULT_OK) {
                    android.widget.Toast.makeText(MainActivity.this, R.string.restarting, android.widget.Toast.LENGTH_SHORT).show();
                    button.postDelayed(() -> button.setEnabled(true), 2500);
                    return;
                }
                // First upgrade: SystemUI can still have the older module loaded.
                new Thread(() -> {
                    boolean restarted = restartWithRoot();
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        button.setEnabled(true);
                        android.widget.Toast.makeText(MainActivity.this, restarted ? R.string.restarting : R.string.restart_unavailable,
                                android.widget.Toast.LENGTH_LONG).show();
                    });
                }, "SystemUI restart").start();
            }
        }, null, RESULT_CANCELED, null, null);
    }

    private static boolean restartWithRoot() {
        Process process = null;
        try {
            // A single numeric PID is required. Never signal an entire process group.
            String command = "p=$(pidof com.android.systemui) || exit 1; "
                    + "case \"$p\" in ''|*[!0-9]*) exit 1;; esac; "
                    + "[ \"$p\" -gt 1 ] && kill -TERM \"$p\"";
            process = new ProcessBuilder("su", "-c", command).start();
            return process.waitFor(30, java.util.concurrent.TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (java.io.IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
        }
    }

    private void inspectResources() {
        if (resourceInfo == null) return;
        try {
            Resources r=getPackageManager().getResourcesForApplication("com.android.systemui");
            java.util.Set<String> ids = new java.util.LinkedHashSet<>();
            int family = VisualConfig.read(this).family;
            for (int level = 0; level <= 4; level++) ids.add(SatelliteFamily.drawable(family, level));
            ids.add("ic_sat_mobiledata");
            StringBuilder found=new StringBuilder();
            for(String name:ids) {
                int id=r.getIdentifier(name,"drawable","com.android.systemui");
                if(id!=0) found.append(name).append("\n");
            }
            if(found.length()==0) resourceInfo.setText(R.string.no_resources);
            else resourceInfo.setText(getString(R.string.resources_found,found.toString()));
        } catch(Exception e) {
            resourceInfo.setText(getString(R.string.resources_error,e.getClass().getSimpleName()));
        }
    }
}
