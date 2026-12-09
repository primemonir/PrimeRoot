package com.primemonir.primerroot;

import android.system.Os;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * v1.0.0 FINAL — the zero-fail kernel reader.
 *
 * <p>The old reader parsed /proc/version only, and the About Device Kernel
 * bento still showed "—" in the field (screenshot 67121). This reader tries
 * three sources in order and never returns an empty string:
 *
 * <ol>
 *   <li>{@link Os#uname()} — {@code release} works on Android 5–16 with no
 *       root and no permission.
 *   <li>{@code System.getProperty("os.version")} — the JVM's copy of the
 *       same release.
 *   <li>The first line of /proc/version, release token extracted.
 * </ol>
 *
 * <p>{@link #shortRelease()} is the display form — "5.15.123-android13" or
 * "6.1.75", never longer than one token. {@link #fullRelease()} is the
 * complete string for Full A–Z Telemetry. Last resort is the literal
 * "unknown" — a kernel value is never rendered as "—" anywhere in v1.0.0.
 */
public final class KernelInfo {

    /** "6.6.102-android14" — digits, dots, and at most one -androidNN. */
    private static final Pattern SHORT_RELEASE =
            Pattern.compile("^(\\d+\\.\\d+\\.\\d+(?:-android\\d+)?)");

    private static String cachedFull;
    private static String cachedShort;

    private KernelInfo() {
    }

    /** Full kernel release string, e.g. "6.6.102-android14-...". Never empty. */
    public static synchronized String fullRelease() {
        if (cachedFull != null) return cachedFull;
        cachedFull = readFullRelease();
        cachedShort = shorten(cachedFull);
        return cachedFull;
    }

    /** Short display kernel, e.g. "5.15.123-android13" or "6.1.75". Never empty. */
    public static synchronized String shortRelease() {
        if (cachedShort != null) return cachedShort;
        fullRelease();
        return cachedShort;
    }

    private static String readFullRelease() {
        // (1) Os.uname().release — the kernel's own release string.
        try {
            String release = Os.uname().release;
            if (release != null && !release.trim().isEmpty()) {
                return release.trim();
            }
        } catch (Throwable ignored) {
            // Fall through to the next source.
        }
        // (2) The JVM property — same release, different pipe.
        try {
            String prop = System.getProperty("os.version");
            if (prop != null && !prop.trim().isEmpty()) {
                return prop.trim();
            }
        } catch (Throwable ignored) {
            // Fall through to the next source.
        }
        // (3) /proc/version: "Linux version 6.6.102-... (builder@host) ..."
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/version"))) {
            String line = r.readLine();
            if (line != null) {
                String[] parts = line.split("\\s+");
                if (parts.length > 2 && !parts[2].isEmpty()) {
                    return parts[2].trim();
                }
            }
        } catch (Throwable ignored) {
            // Fall through to the last resort.
        }
        return "unknown";
    }

    /** "6.6.102-android14-8-00001-g..." -> "6.6.102-android14". */
    private static String shorten(String full) {
        if (full == null || full.isEmpty()) return "unknown";
        String first = full.split("\\s+")[0];
        Matcher m = SHORT_RELEASE.matcher(first);
        if (m.find()) return m.group(1);
        return first.toLowerCase(Locale.ROOT).startsWith("linux") ? "unknown" : first;
    }
}
