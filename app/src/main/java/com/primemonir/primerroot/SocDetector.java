package com.primemonir.primerroot;

import android.os.Build;

/**
 * v3.0 — multi-source SoC detector for the About Device Processor card.
 *
 * <p>v2.2.2 showed "—" for the Processor on Prime's TECNO KM5 even though
 * the cores + max GHz line below it read fine: {@code /proc/cpuinfo} on
 * this device carries no usable "Hardware" / "model name" line, so the
 * single-source reader gave up. This detector tries, in order:
 *
 * <ol>
 *   <li>{@link Build#SOC_MODEL} (API 31+, the platform's own answer).
 *   <li>{@code getprop} {@code ro.soc.model} /
 *       {@code ro.board.platform} / {@code ro.hardware.chipname} /
 *       {@code ro.mediatek.platform} (via the hidden SystemProperties API
 *       by reflection — no permission, no new dependency).
 *   <li>{@code /proc/cpuinfo} "Hardware" / "model name" / "Processor".
 *   <li>{@link Build#HARDWARE}.
 * </ol>
 *
 * <p>It NEVER returns "—": the last resort is "ARM SoC", so the card
 * always names something real instead of an empty dash.
 */
public final class SocDetector {

    private SocDetector() {
    }

    /** The best SoC model name available, never null/empty/"—". */
    public static String socModel() {
        String s;
        s = clean(Build.SOC_MODEL);
        if (s != null) return s;
        s = clean(getProp("ro.soc.model"));
        if (s != null) return s;
        s = clean(getProp("ro.board.platform"));
        if (s != null) return s;
        s = clean(getProp("ro.hardware.chipname"));
        if (s != null) return s;
        s = clean(getProp("ro.mediatek.platform"));
        if (s != null) return s;
        s = clean(readCpuinfoField());
        if (s != null) return s;
        s = clean(Build.HARDWARE);
        if (s != null) return s;
        return "ARM SoC";
    }

    private static String clean(String v) {
        if (v == null) return null;
        v = v.trim();
        if (v.isEmpty() || "—".equals(v) || "unknown".equalsIgnoreCase(v)) return null;
        return v;
    }

    /** Hidden android.os.SystemProperties#get(String) by reflection. */
    private static String getProp(String key) {
        try {
            Class<?> cls = Class.forName("android.os.SystemProperties");
            java.lang.reflect.Method m = cls.getMethod("get", String.class);
            Object v = m.invoke(null, key);
            return v instanceof String ? (String) v : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** /proc/cpuinfo: "Hardware" on ARM, "model name" on x86, "Processor" last. */
    private static String readCpuinfoField() {
        String hardware = null;
        String processor = null;
        try (java.io.BufferedReader r = new java.io.BufferedReader(
                new java.io.FileReader("/proc/cpuinfo"))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("model name")) {
                    return line.substring(line.indexOf(':') + 1).trim();
                }
                if (line.startsWith("Hardware") && hardware == null) {
                    hardware = line.substring(line.indexOf(':') + 1).trim();
                }
                if (line.startsWith("Processor") && processor == null) {
                    processor = line.substring(line.indexOf(':') + 1).trim();
                }
            }
        } catch (Exception e) {
            return null;
        }
        if (hardware != null && !hardware.isEmpty()) return hardware;
        return processor;
    }
}
