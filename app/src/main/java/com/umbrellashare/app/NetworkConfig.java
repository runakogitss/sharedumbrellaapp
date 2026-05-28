package com.umbrellashare.app;

public class NetworkConfig {
    // Make sure this base URL points to the 10.0.2.2 emulator bridge on port 8080
    public static final String BASE_URL = "http://10.0.2.2:8080";

    // Check this line carefully for spelling!
    // It must be /api/users/login (with an 's' on users)
    public static final String LOGIN_URL = BASE_URL + "/api/users/login";

    // Your registration endpoint
    public static final String REGISTER_URL = BASE_URL + "/api/users/register";

    // Your connection test endpoint
    public static final String DB_CHECK_URL = BASE_URL + "/api/umbrella/stations";

    // User profile endpoint
    public static final String PROFILE_URL = BASE_URL + "/api/users/profile";

    // Balance deduction endpoint
    public static final String DEDUCT_BALANCE_URL = BASE_URL + "/api/users/deduct";

    // Rental operations
    public static final String RETURN_URL = BASE_URL + "/api/rental/return";
    public static final String HISTORY_URL = BASE_URL + "/api/rental/records";
    public static final String TYPES_URL = BASE_URL + "/api/rental/types";

    // Weather Recommendation
    public static final String WEATHER_RECOMMEND_URL = BASE_URL + "/api/weather/recommend";
}