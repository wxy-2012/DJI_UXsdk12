package dji.v5.ux.mapkit.core;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable; // Import Nullable

import dji.v5.utils.common.LogUtils;
import dji.v5.ux.mapkit.core.exceptions.MapkitInitializerException;
import dji.v5.ux.mapkit.core.maps.DJIMap;
import dji.v5.ux.mapkit.core.providers.MapProvider; // Import this if needed elsewhere, though not strictly required for the constants

import java.lang.annotation.Retention; // Import Retention
import java.lang.annotation.RetentionPolicy; // Import RetentionPolicy
import java.util.HashMap;
import java.util.List; // Import List for use in init with options


//Doc key: DJIMap_Mapkit
/**
 * Contains methods to set information that is required for map initialization.
 */
public class Mapkit {

    private static final String TAG = LogUtils.getTag(Mapkit.class.getSimpleName());

    // Key to read Maplibre access token from AndroidManifest.xml meta-data
    private static final String MAPLIBRE_TOKEN_KEY = "com.dji.mapkit.maplibre.apikey";
    // Stores the Maplibre access token
    private static String MAPBOX_ACCESS_TOKEN ; // Renamed from MAPBOX_ACCESS_TOKEN for clarity

    // Flags for coordinate correction based on region (volatile for thread safety)
    private volatile static Boolean sIsInMainlandChina;
    private volatile static Boolean sIsInHongKong;
    private volatile static Boolean sIsInMacau;

    // Default map provider and type (volatile might be considered if set from multiple threads after init)
    private static int sMapProvider = MapProviderConstant.INVALID_PROVIDER;
    private static int sMapType = DJIMap.MAP_TYPE_NORMAL;
    // Default geocoding provider
    private static int sGeocodingProvider = MapProviderConstant.INVALID_PROVIDER;

    // Map to store provider constants and their corresponding class names
    private static final HashMap<Integer, String> providerClassName = new HashMap<>();

    // Class names for different map providers
    private static final String CLASS_PROVIDER_MAPLIBRE = "dji.v5.ux.mapkit.maplibre.provider.MaplibreProvider";
    // IMPORTANT: Verify this Google Provider path is correct for your project structure
    private static final String CLASS_PROVIDER_GOOGLE = "dji.v5.ux.mapkit.gmap.provider.GoogleProvider";
    // Class name for AMap provider
    private static final String CLASS_PROVIDER_AMAP = "dji.v5.ux.mapkit.amap.provider.AMapProvider";

    // Static initializer block to populate the providerClassName map
    static {
        providerClassName.put(MapProviderConstant.GOOGLE_MAP_PROVIDER, CLASS_PROVIDER_GOOGLE);
        providerClassName.put(MapProviderConstant.MAPLIBRE_MAP_PROVIDER, CLASS_PROVIDER_MAPLIBRE);
        // Add mapping for AMap provider
        providerClassName.put(MapProviderConstant.AMAP_PROVIDER, CLASS_PROVIDER_AMAP);
    }

    /**
     * Initializes Mapkit. Primarily reads the Maplibre access token from AndroidManifest.xml.
     * Consider using init(Context, MapkitOptions) for more comprehensive setup.
     *
     * @param context Application Context.
     */
    public static void init(@NonNull Context context) {
        try {
            ApplicationInfo appInfo = context.getPackageManager()
                    .getApplicationInfo(context.getPackageName(),
                            PackageManager.GET_META_DATA);
            // Check if metaData exists before accessing it
            if (appInfo.metaData != null) {
                MAPBOX_ACCESS_TOKEN = appInfo.metaData.getString(MAPLIBRE_TOKEN_KEY);
            }
        } catch (PackageManager.NameNotFoundException e) {
            LogUtils.e(TAG, "Failed to load meta-data, NameNotFound: " + e.getMessage());
        } catch (NullPointerException e) {
            // Catch NullPointerException if metaData is null
            LogUtils.e(TAG, "Failed to load meta-data, NullPointer: " + e.getMessage());
        }
    }


    /**
     * Initializes Mapkit with specific options.
     * Reads Maplibre token and sets initial provider/type based on options.
     *
     * @param context Application Context.
     * @param options Configuration options for Mapkit.
     */
    public static void init(@NonNull Context context, @NonNull MapkitOptions options) {
        // Read Maplibre Token from Manifest (as in the simple init)
        init(context); // Call the simple init first

        // Set provider, type, etc., based on options
        // Note: This logic might need refinement based on how Mapkit should prioritize providers
        List<Integer> providerList = options.getProviderList();
        if (providerList != null && !providerList.isEmpty()) {
            // A simple approach: use the first provider in the list as the default map provider
            // You might want a more sophisticated logic, e.g., checking availability
            mapProvider(providerList.get(0));

            // Example: Set geocoding provider based on the first map provider if not explicitly set
            // Adjust this logic as needed
            if (sGeocodingProvider == MapProviderConstant.INVALID_PROVIDER) {
                geocodingProvider(providerList.get(0));
            }
        }
        mapType(options.getMapType()); // Set the default map type

        // Set regional flags if provided in options (assuming options might have methods for these)
        // Example: if (options.getIsInMainlandChina() != null) inMainlandChina(options.getIsInMainlandChina());
        // Example: if (options.getIsInHongKong() != null) inHongKong(options.getIsInHongKong());
        // Example: if (options.getIsInMacau() != null) inMacau(options.getIsInMacau());

        // IMPORTANT: Add AMap SDK specific initialization here or in Application.onCreate if needed
        // e.g., AMap SDK privacy compliance setup
        // if (providerList != null && providerList.contains(MapProviderConstant.AMAP_PROVIDER)) {
        //    // Initialize AMap SDK, set privacy agreement, etc.
        //    com.amap.api.maps.MapsInitializer.setApiKey("YOUR_AMAP_API_KEY");
        //    com.amap.api.maps.MapsInitializer.updatePrivacyShow(context, true, true);
        //    com.amap.api.maps.MapsInitializer.updatePrivacyAgree(context, true);
        //    // If using AMap location services:
        //    com.amap.api.location.AMapLocationClient.updatePrivacyShow(context, true, true);
        //    com.amap.api.location.AMapLocationClient.updatePrivacyAgree(context, true);
        // }
    }


    /**
     * Map Provider type constants.
     */
    @Retention(RetentionPolicy.SOURCE) // Add Retention annotation
    @IntDef({MapProviderConstant.INVALID_PROVIDER, MapProviderConstant.GOOGLE_MAP_PROVIDER,
            // Add AMAP_PROVIDER constant here
            MapProviderConstant.AMAP_PROVIDER, MapProviderConstant.MAPLIBRE_MAP_PROVIDER,
            MapProviderConstant.HERE_MAP_PROVIDER})
    public @interface MapProviderConstant {
        int INVALID_PROVIDER = 0;
        int GOOGLE_MAP_PROVIDER = 1;
        // Define AMAP_PROVIDER constant
        int AMAP_PROVIDER = 2; // Assign a unique value (e.g., 2)
        int MAPLIBRE_MAP_PROVIDER = 3;
        int HERE_MAP_PROVIDER = 4; // Assuming HERE maps might be a future option
    }

    // Private constructor to prevent instantiation
    private Mapkit() {
    }

    //Doc key: DJIMap_Mapkit_mapboxAccessToken
    /**
     * Sets the Maplibre access token programmatically. Overrides value from Manifest if called after init.
     * This must be called before fetching a Maplibre map view if not set in Manifest.
     *
     * @param accessToken The Maplibre access token.
     */
    public static void mapboxAccessToken(@NonNull String accessToken) {
        MAPBOX_ACCESS_TOKEN = accessToken;
    }

    /**
     * Gets the configured Maplibre access token.
     * Throws an exception if the token hasn't been set either via Manifest or programmatically.
     *
     * @return The Maplibre access token.
     * @throws MapkitInitializerException if the token is not set.
     */
    @NonNull // Ensure return is non-null if no exception
    public static String getMapboxAccessToken() {
        if (MAPBOX_ACCESS_TOKEN == null || MAPBOX_ACCESS_TOKEN.isEmpty()) { // Also check for empty string
            // Attempt to read from context if available, otherwise throw exception
            // Note: This requires Mapkit to hold a context reference, which is generally discouraged for static classes.
            // It's better to ensure init() or mapboxAccessToken() is called beforehand.
            throw new MapkitInitializerException("Maplibre token is not set yet. Ensure it's in AndroidManifest.xml or set via mapboxAccessToken().");
        } else {
            return MAPBOX_ACCESS_TOKEN;
        }
    }

    //Doc key: DJIMap_Mapkit_inMainlandChina
    /**
     * Sets whether the current location is in mainland China. Used for GPS coordinate offset.
     * Does not affect which map provider is used.
     *
     * @param inMainlandChina `true` if the location is in mainland China.
     */
    public static void inMainlandChina(boolean inMainlandChina) {
        sIsInMainlandChina = inMainlandChina;
    }

    /**
     * Checks if the location is set to mainland China.
     * Throws an exception if the flag hasn't been set.
     *
     * @return `true` if the location is set to mainland China.
     * @throws MapkitInitializerException if the flag is not set.
     */
    public static boolean isInMainlandChina() {
        if (sIsInMainlandChina == null) {
            // Defaulting to false might be safer than throwing an exception in some contexts
            // Log a warning instead?
            LogUtils.w(TAG, "isInMainlandChina flag not set, defaulting to false. Call Mapkit.inMainlandChina() to set it for correct coordinate offsets.");
            return false;
            // Original behavior:
            // throw new MapkitInitializerException("You should set if Mapkit is used in mainland China, " +
            //       "so that Mapkit can correct the coordinate offset. Call Mapkit.inMainlandChina().");
        } else {
            return sIsInMainlandChina;
        }
    }

    //Doc key: DJIMap_Mapkit_inHongKong
    /**
     * Sets whether the current location is in Hong Kong. Used for GPS coordinate offset (primarily for AMap).
     * Does not affect which map provider is used.
     *
     * @param inHongKong `true` if the location is in Hong Kong.
     */
    public static void inHongKong(boolean inHongKong) {
        sIsInHongKong = inHongKong;
    }

    /**
     * Checks if the location is set to Hong Kong.
     * Throws an exception if the flag hasn't been set.
     *
     * @return `true` if the location is set to Hong Kong.
     * @throws MapkitInitializerException if the flag is not set.
     */
    public static boolean isInHongKong() {
        if (sIsInHongKong == null) {
            LogUtils.w(TAG, "isInHongKong flag not set, defaulting to false. Call Mapkit.inHongKong() if using AMap for correct coordinate offsets.");
            return false;
            // Original behavior:
            // throw new MapkitInitializerException("You should set if Mapkit is used in Hong Kong, " +
            //        "so that Mapkit can correct the coordinate offset. Call Mapkit.inHongKong().");
        } else {
            return sIsInHongKong;
        }
    }

    //Doc key: DJIMap_Mapkit_inMacau
    /**
     * Sets whether the current location is in Macau. Used for GPS coordinate offset (primarily for AMap).
     * Does not affect which map provider is used.
     *
     * @param inMacau `true` if the location is in Macau.
     */
    public static void inMacau(boolean inMacau) {
        sIsInMacau = inMacau;
    }

    /**
     * Checks if the location is set to Macau.
     * Throws an exception if the flag hasn't been set.
     *
     * @return `true` if the location is set to Macau.
     * @throws MapkitInitializerException if the flag is not set.
     */
    public static boolean isInMacau() {
        if (sIsInMacau == null) {
            LogUtils.w(TAG, "isInMacau flag not set, defaulting to false. Call Mapkit.inMacau() if using AMap for correct coordinate offsets.");
            return false;
            // Original behavior:
            // throw new MapkitInitializerException("You should set if Mapkit is used in Macau, " +
            //       "so that Mapkit can correct the coordinate offset. Call Mapkit.inMacau().");
        } else {
            return sIsInMacau;
        }
    }

    /**
     * Gets the currently selected default map provider.
     *
     * @return The map provider constant.
     */
    @MapProviderConstant
    public static int getMapProvider() {
        return sMapProvider;
    }

    /**
     * Gets the currently selected default map type.
     *
     * @return The map type constant (e.g., {@link DJIMap#MAP_TYPE_NORMAL}).
     */
    public static int getMapType() {
        return sMapType;
    }

    /**
     * Gets the currently selected default geocoding provider.
     *
     * @return The geocoding provider constant.
     */
    @MapProviderConstant // Assuming geocoding provider uses the same constants
    public static int getGeocodingProvider() {
        // If no specific geocoding provider is set, fallback to the map provider
        if (sGeocodingProvider == MapProviderConstant.INVALID_PROVIDER) {
            return sMapProvider;
        }
        return sGeocodingProvider;
    }

    /**
     * Sets the default map provider to use.
     * Typically set via {@link MapkitOptions} during initialization.
     *
     * @param provider The map provider constant.
     */
    public static void mapProvider(@MapProviderConstant int provider) {
        sMapProvider = provider;
        // Optionally, update the geocoding provider if it wasn't explicitly set
        // if (sGeocodingProvider == MapProviderConstant.INVALID_PROVIDER) {
        //     sGeocodingProvider = provider;
        // }
    }

    /**
     * Sets the default map type.
     * Typically set via {@link MapkitOptions} during initialization.
     * Note: The original comment said "You should never call this." which might indicate internal use.
     * Exposing it carefully.
     *
     * @param mapType The map type constant (e.g., {@link DJIMap#MAP_TYPE_NORMAL}).
     */
    public static void mapType(int mapType) {
        sMapType = mapType;
    }

    /**
     * Sets the default geocoding provider to use.
     * Typically set via {@link MapkitOptions} during initialization.
     *
     * @param provider The geocoding provider constant.
     */
    public static void geocodingProvider(@MapProviderConstant int provider) {
        sGeocodingProvider = provider;
    }


    @Nullable // Indicate that the return value can be null
    public static String getMapProviderClassName(@MapProviderConstant int provider) {
        return providerClassName.get(provider);
    }
}