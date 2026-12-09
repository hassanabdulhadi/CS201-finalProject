package com.longshot.catalog;

/** Great-circle distance helpers. The DKU reference point is the OpenStreetMap centroid of the campus (way/391142183). */
public final class GeoUtils {

    public static final double DKU_LAT = 31.4174890;
    public static final double DKU_LON = 120.8952325;
    private static final double EARTH_RADIUS_M = 6_371_008.8;

    private GeoUtils() { }

    /** Haversine distance in meters. */
    public static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double p1 = Math.toRadians(lat1);
        double p2 = Math.toRadians(lat2);
        double dp = Math.toRadians(lat2 - lat1);
        double dl = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dp / 2) * Math.sin(dp / 2)
                + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return 2 * EARTH_RADIUS_M * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    public static double distanceFromDku(double lat, double lon) {
        return haversineMeters(DKU_LAT, DKU_LON, lat, lon);
    }

    public static String formatDistance(double meters) {
        if (meters < 1000) {
            return Math.round(meters) + " m";
        }
        return String.format(java.util.Locale.ROOT, "%.1f km", meters / 1000.0);
    }
}
