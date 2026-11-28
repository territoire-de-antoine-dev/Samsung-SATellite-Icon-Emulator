package fr.territoire.satvisual;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

/** Paramètres purement graphiques. Ne modifie aucun statut de connexion. */
public final class VisualConfig {
  static final String URI = "content://fr.territoire.satvisual.settings";
  static final String REFRESH = "fr.territoire.satvisual.REFRESH";
  static final String RESTART = "fr.territoire.satvisual.RESTART_SYSTEMUI";
  static final String RESTART_PERMISSION = "fr.territoire.satvisual.permission.RESTART_SYSTEMUI";
  int family = 0;
  boolean alwaysShowSat;
  boolean enabled = false;
  int mode = 0; // NTN, SOS, Starlink, Recherche (tous fictifs)
  int level = 3;
  int offset = 105;
  int tone = 0;
  static int cap(int n,int lo,int hi) { return Math.max(lo, Math.min(hi,n)); }
  static SharedPreferences preferences(Context ctx) {
    return ctx.getSharedPreferences("visual",Context.MODE_PRIVATE);
  }
  static VisualConfig read(Context ctx) {
    SharedPreferences p = preferences(ctx);
    VisualConfig c = new VisualConfig();
    c.enabled = p.getBoolean("enabled",false);
    c.family = cap(p.getInt("family",0),0,2);
    c.alwaysShowSat = p.getBoolean("alwaysShowSat",false);
    c.mode = cap(p.getInt("mode",0),0,3);
    c.level = cap(p.getInt("level",3),0,4);
    c.offset = cap(p.getInt("offset",105),0,250);
    c.tone = cap(p.getInt("tone",0),0,1);
    return c;
  }
  void apply(Context ctx) {
    preferences(ctx).edit()
      .putBoolean("enabled",enabled).putInt("mode",mode)
      .putInt("family",family).putBoolean("alwaysShowSat",alwaysShowSat)
      .putInt("level",level).putInt("offset",offset)
      .putInt("tone",tone).apply();
    broadcast(ctx);
  }
  void broadcast(Context ctx) {
    ctx.sendBroadcast(new android.content.Intent(REFRESH).setPackage("com.android.systemui")
        .putExtras(toBundle()));
  }
  Bundle toBundle() {
    Bundle b = new Bundle();
    b.putBoolean("enabled",enabled); b.putInt("mode",mode); b.putInt("level",level);
    b.putInt("offset",offset); b.putInt("tone",tone);
    b.putInt("family",family); b.putBoolean("alwaysShowSat",alwaysShowSat);
    return b;
  }
  static VisualConfig fromBundle(Bundle b) {
    VisualConfig c = new VisualConfig();
    if (b == null) return c;
    c.enabled = b.getBoolean("enabled",false);
    c.family = cap(b.getInt("family",0),0,2);
    c.alwaysShowSat = b.getBoolean("alwaysShowSat",false);
    c.mode = cap(b.getInt("mode",0),0,3);
    c.level = cap(b.getInt("level",3),0,4);
    c.offset = cap(b.getInt("offset",105),0,250);
    c.tone = cap(b.getInt("tone",0),0,1);
    return c;
  }
}
