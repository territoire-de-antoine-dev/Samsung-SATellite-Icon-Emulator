package fr.territoire.satvisual;

final class SatelliteFamily {
    static String drawable(int family, int level) {
        if (family == 2) return "stat_sys_sos_satellite_chn_" + level;
        if (family == 1) {
            if (level == 0) return "stat_sys_sos_satellite_null_vzw";
            // Verizon supplies three lit states for the four nonzero slider positions.
            return "stat_sys_sos_satellite_vzw_" + Math.min(level - 1, 2);
        }
        return level == 0 ? "stat_sys_sos_satellite_null" : "stat_sys_sos_satellite_" + (level - 1);
    }
}
