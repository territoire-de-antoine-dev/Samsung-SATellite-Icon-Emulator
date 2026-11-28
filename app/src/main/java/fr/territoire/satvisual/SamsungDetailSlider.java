package fr.territoire.satvisual;

import android.content.ComponentName;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

final class SamsungDetailSlider {
    private static final ComponentName COMPONENT =
            new ComponentName("fr.territoire.satvisual", "fr.territoire.satvisual.SatelliteTile");
    private static boolean isSatellite(Object tile) {
        return COMPONENT.equals(XposedHelpers.getObjectField(tile, "mComponent"));
    }

    static void install(ClassLoader loader) {
        // RemoteViews can deliver preset clicks but cannot bind a SeekBar drag listener.
        // Upgrade only our own already-inflated panel; leave Samsung in charge of the dialog.
        try {
            Class<?> adapter = XposedHelpers.findClassIfExists(
                    "com.android.systemui.qs.external.CustomTile$CustomDetailAdapter", loader);
            if (adapter == null) return;
            Class<?> customTile = XposedHelpers.findClass("com.android.systemui.qs.external.CustomTile", loader);
            // Samsung otherwise probes the remote service before it has finished binding.
            // A null adapter turns the long press into an ordinary tile click.
            XposedHelpers.findAndHookMethod(customTile, "getDetailAdapter", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (!isSatellite(p.thisObject)) return;
                    Object nativeAdapter = XposedHelpers.getObjectField(p.thisObject, "mDetailAdapter");
                    if (nativeAdapter != null) p.setResult(nativeAdapter);
                }
            });
            XposedHelpers.findAndHookMethod(adapter, "createDetailView", Context.class, View.class, ViewGroup.class,
                    new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    Object tile = XposedHelpers.getSurroundingThis(p.thisObject);
                    if (!isSatellite(tile) || p.hasThrowable()) return;
                    View root = (View) p.getResult();
                    if (root == null) {
                        Context ctx = (Context) p.args[0];
                        android.os.Bundle data = ctx.getContentResolver().call(android.net.Uri.parse(VisualConfig.URI),
                                "tileDetail", null, null);
                        android.widget.RemoteViews panel = data == null ? null : data.getParcelable("panel");
                        if (panel == null) return;
                        root = panel.apply(ctx, (ViewGroup) p.args[2]);
                        p.setResult(root);
                    }
                    RadioGroup levels = root.findViewById(R.id.detail_levels);
                    if (levels != null) attach(levels, root.findViewById(R.id.detail_strength));
                }
            });
        } catch (Throwable e) {
            XposedBridge.log("SATIconEmul: Samsung detail slider unavailable: " + e);
        }
    }

    private static void attach(RadioGroup levels, TextView label) {
        if (label == null || !(levels.getParent() instanceof LinearLayout)) return;
        LinearLayout layout = (LinearLayout) levels.getParent();
        Context ctx = levels.getContext();
        int selected = levels.indexOfChild(levels.findViewById(levels.getCheckedRadioButtonId()));
        if (selected < 0) return;
        SeekBar slider = new SeekBar(ctx);
        android.content.res.ColorStateList white = android.content.res.ColorStateList.valueOf(android.graphics.Color.WHITE);
        slider.setThumbTintList(white);
        slider.setProgressTintList(white);
        slider.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0x80FFFFFF));
        slider.setMax(4);
        slider.setProgress(selected);
        slider.setId(View.generateViewId());
        label.setLabelFor(slider.getId());
        label.setText(ctx.getString(R.string.level_label, selected));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int level, boolean fromUser) {
                if (!fromUser) return;
                label.setText(ctx.getString(R.string.level_label, level));
                levels.getChildAt(level).performClick();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        int height = Math.round(48 * ctx.getResources().getDisplayMetrics().density);
        layout.addView(slider, layout.indexOfChild(levels), new LinearLayout.LayoutParams(-1, height));
        levels.setVisibility(View.GONE);
    }
}
