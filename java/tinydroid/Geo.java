package tinydroid;

import android.location.Criteria;
import android.location.ILocationListener;
import android.location.ILocationManager;
import android.location.Location;
import android.location.LocationRequest;
import android.os.Bundle;
import android.os.SystemClock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A place that somebody chose, not one that was measured: --geo lat,lon at the start, or "geo lat lon" in a script.
 * Without either there is no place at all, as before. What an app under development needs is a position to draw
 * and to react to; pretending to measure one would be a disguise, so the provider is called "gps" but the
 * accuracy is round and the fix only moves when somebody moves it.
 */
public abstract class Geo extends ILocationManager.Stub {
    private static volatile double[] at;   // latitude, longitude, altitude
    private static final List<ILocationListener> ears = new CopyOnWriteArrayList<>();

    static { fix(android.os.SystemProperties.get("tinydroid.geo", "")); }

    /** "lat,lon" or "lat lon", altitude as a third number if there is one; empty: no place */
    public static void fix(String s) {
        String[] v = s.trim().split("[, ]+");
        try { at = v.length >= 2 && !v[0].isEmpty() ? new double[] { Double.parseDouble(v[0]), Double.parseDouble(v[1]), v.length > 2 ? Double.parseDouble(v[2]) : 0 } : null; }
        catch (NumberFormatException e) { at = null; }
        Location l = here();
        if (l != null) for (ILocationListener e : ears) try { e.onLocationChanged(l); } catch (Exception x) { }
    }

    private static Location here() {
        double[] a = at;
        if (a == null) return null;
        Location l = new Location("gps");
        l.setLatitude(a[0]); l.setLongitude(a[1]); l.setAltitude(a[2]);
        l.setAccuracy(10f);
        l.setTime(System.currentTimeMillis());
        l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        Bundle b = new Bundle(); b.putInt("satellites", 8); l.setExtras(b);
        return l;
    }

    public static String describe() { Location l = here(); return l == null ? "  no place chosen (--geo lat,lon, or geo lat lon in a script)\n" : "  gps: " + l.getLatitude() + "," + l.getLongitude() + " alt=" + l.getAltitude() + " acc=" + l.getAccuracy() + "\n  providers: gps network passive\n"; }

    @Override public Location getLastLocation(LocationRequest request, String packageName, String attributionTag) { return here(); }
    @Override public boolean getCurrentLocation(LocationRequest request, android.os.ICancellationSignal cancellationSignal, ILocationListener listener, String packageName, String attributionTag, String listenerId) { Location l = here(); if (l != null && listener != null) try { listener.onLocationChanged(l); } catch (Exception e) { } return l != null; }
    @Override public void requestLocationUpdates(LocationRequest request, ILocationListener listener, android.app.PendingIntent intent, String packageName, String attributionTag, String listenerId) {
        if (listener != null && !ears.contains(listener)) ears.add(listener);
        Location l = here();
        if (l != null && listener != null) try { listener.onLocationChanged(l); } catch (Exception e) { }
    }
    @Override public void removeUpdates(ILocationListener listener, android.app.PendingIntent intent) { ears.remove(listener); }
    @Override public List<String> getProviders(Criteria criteria, boolean enabledOnly) { return new ArrayList<>(java.util.Arrays.asList("gps", "network", "passive")); }
    @Override public String getBestProvider(Criteria criteria, boolean enabledOnly) { return "gps"; }
    @Override public java.util.List<String> getAllProviders() { return new ArrayList<>(java.util.Arrays.asList("gps", "network", "passive")); }
    @Override public boolean isProviderEnabledForUser(String provider, int userId) { return at != null && ("gps".equals(provider) || "network".equals(provider) || "passive".equals(provider)); }
    @Override public boolean isLocationEnabledForUser(int userId) { return at != null; }
}
