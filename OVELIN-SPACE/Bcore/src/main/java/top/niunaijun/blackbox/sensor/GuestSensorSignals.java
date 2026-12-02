package top.niunaijun.blackbox.sensor;

/**
 * Generates the values a cloned app sees for each supported sensor type. Values are smooth and
 * deterministic for a given clone seed, so a clone never reports real hardware readings.
 */
final class GuestSensorSignals {

    static final int TYPE_ACCELEROMETER = 1;
    static final int TYPE_MAGNETIC_FIELD = 2;
    static final int TYPE_GYROSCOPE = 4;
    static final int TYPE_LIGHT = 5;
    static final int TYPE_PROXIMITY = 8;

    /** The only sensor types a clone is allowed to see. */
    static final int[] SUPPORTED_TYPES = {
            TYPE_ACCELEROMETER, TYPE_MAGNETIC_FIELD, TYPE_GYROSCOPE, TYPE_LIGHT, TYPE_PROXIMITY
    };

    static final class Identity {
        final String name;
        final String vendor;
        final int version;
        final float maxRange;
        final float resolution;
        final float power;

        Identity(String name, String vendor, int version, float maxRange, float resolution, float power) {
            this.name = name;
            this.vendor = vendor;
            this.version = version;
            this.maxRange = maxRange;
            this.resolution = resolution;
            this.power = power;
        }
    }

    private GuestSensorSignals() {
    }

    private static final String[] ACCEL_NAMES = {"LSM6DSO Accelerometer", "BMI160 Accelerometer", "ICM-42607 Accelerometer"};
    private static final String[] ACCEL_VENDORS = {"STMicroelectronics", "Bosch", "TDK-InvenSense"};
    private static final float[] ACCEL_RANGE = {78.4532f, 39.2266f, 78.4532f};
    private static final float[] ACCEL_RES = {0.0023956f, 0.0011978f, 0.0023956f};
    private static final float[] ACCEL_POWER = {0.18f, 0.18f, 0.2f};

    private static final String[] GYRO_NAMES = {"LSM6DSO Gyroscope", "BMI160 Gyroscope", "ICM-42607 Gyroscope"};
    private static final float[] GYRO_RANGE = {34.906586f, 34.906586f, 34.906586f};
    private static final float[] GYRO_RES = {0.0012217f, 0.0010681f, 0.0010681f};
    private static final float[] GYRO_POWER = {0.9f, 0.85f, 0.9f};

    private static final String[] MAG_NAMES = {"AK09918 Magnetometer", "MMC5603NJ Magnetometer", "AK09916C Magnetometer"};
    private static final String[] MAG_VENDORS = {"AKM", "MEMSIC", "AKM"};
    private static final float[] MAG_RANGE = {4912f, 3000f, 4912f};
    private static final float[] MAG_RES = {0.15f, 0.0625f, 0.15f};
    private static final float[] MAG_POWER = {1.1f, 0.6f, 1.1f};

    private static final String[] LIGHT_NAMES = {"TCS3701 Light", "STK3A5x Light", "LTR-559 Light"};
    private static final String[] LIGHT_VENDORS = {"ams", "Sensortek", "LITE-ON"};
    private static final float[] LIGHT_RANGE = {10000f, 65535f, 64000f};
    private static final float[] LIGHT_POWER = {0.15f, 0.15f, 0.1f};

    private static final String[] PROX_NAMES = {"TCS3701 Proximity", "STK3A5x Proximity", "LTR-559 Proximity"};

    static boolean isSupportedType(int type) {
        for (int supported : SUPPORTED_TYPES) {
            if (supported == type) return true;
        }
        return false;
    }

    static Identity identity(int type, int seed) {
        int pick = ((seed >>> (type & 7)) & 0x7fffffff) % 3;
        switch (type) {
            case TYPE_ACCELEROMETER:
                return new Identity(ACCEL_NAMES[pick], ACCEL_VENDORS[pick], 1,
                        ACCEL_RANGE[pick], ACCEL_RES[pick], ACCEL_POWER[pick]);
            case TYPE_GYROSCOPE:
                return new Identity(GYRO_NAMES[pick], ACCEL_VENDORS[pick], 1,
                        GYRO_RANGE[pick], GYRO_RES[pick], GYRO_POWER[pick]);
            case TYPE_MAGNETIC_FIELD:
                return new Identity(MAG_NAMES[pick], MAG_VENDORS[pick], 1,
                        MAG_RANGE[pick], MAG_RES[pick], MAG_POWER[pick]);
            case TYPE_LIGHT:
                return new Identity(LIGHT_NAMES[pick], LIGHT_VENDORS[pick], 1,
                        LIGHT_RANGE[pick], 1f, LIGHT_POWER[pick]);
            case TYPE_PROXIMITY:
            default:
                return new Identity(PROX_NAMES[pick], LIGHT_VENDORS[pick], 1, 5f, 1f, 0.15f);
        }
    }

    private static float wave(double t, double frequency, double phase) {
        return (float) Math.sin(2.0 * Math.PI * frequency * t + phase);
    }

    private static float noise(int seed, double t, int axis) {
        double a = Math.sin(t * 37.1 + seed * 0.731 + axis * 1.7);
        double b = Math.sin(t * 91.7 + seed * 1.313 + axis * 2.9);
        return (float) (a * b);
    }

    private static void put(float[] out, int index, float value) {
        if (index < out.length) out[index] = value;
    }

    /** Fill {@code out} for this sensor type. Returns false for a type that has no generator. */
    static boolean fill(int type, GuestSensorScenarios.Scenarios scenarios, int seed,
                        long timestampNanos, float maxRange, float[] out) {
        double t = timestampNanos / 1.0e9;
        switch (type) {
            case TYPE_ACCELEROMETER: {
                String scenario = scenarios.accelerometer;
                float x;
                float y;
                float z;
                if ("STATIC".equals(scenario)) {
                    x = 0.02f;
                    y = 0.05f;
                    z = 9.79f;
                } else {
                    x = 0.18f;
                    y = 9.62f;
                    z = 1.62f;
                    float swing = 0.7f * wave(t, 0.55 + (seed & 7) * 0.04, seed);
                    if ("LINEAR_X".equals(scenario)) x += swing;
                    else if ("LINEAR_Y".equals(scenario)) y += swing;
                    else z += swing;
                }
                put(out, 0, x + 0.015f * noise(seed, t, 0));
                put(out, 1, y + 0.015f * noise(seed, t, 1));
                put(out, 2, z + 0.015f * noise(seed, t, 2));
                return true;
            }
            case TYPE_GYROSCOPE: {
                String scenario = scenarios.gyroscope;
                float rate = "STATIC".equals(scenario) ? 0f : 0.32f * wave(t, 0.4 + (seed & 3) * 0.05, seed * 0.3);
                put(out, 0, ("ROTATE_X".equals(scenario) ? rate : 0f) + 0.002f * noise(seed, t, 3));
                put(out, 1, ("ROTATE_Y".equals(scenario) ? rate : 0f) + 0.002f * noise(seed, t, 4));
                put(out, 2, ("ROTATE_Z".equals(scenario) ? rate : 0f) + 0.002f * noise(seed, t, 5));
                return true;
            }
            case TYPE_MAGNETIC_FIELD: {
                String scenario = scenarios.magnetometer;
                float horizontal = 21.5f + 0.4f * wave(t, 0.03, seed);
                float x = 0.4f;
                float y = 0.4f;
                if ("NORTH".equals(scenario)) y = horizontal;
                else if ("EAST".equals(scenario)) x = horizontal;
                else if ("SOUTH".equals(scenario)) y = -horizontal;
                else x = -horizontal;
                put(out, 0, x + 0.25f * noise(seed, t, 6));
                put(out, 1, y + 0.25f * noise(seed, t, 7));
                put(out, 2, -41f + 0.25f * noise(seed, t, 8));
                return true;
            }
            case TYPE_LIGHT: {
                String scenario = scenarios.light;
                float lux;
                if ("DARK".equals(scenario)) lux = 3f;
                else if ("BRIGHT".equals(scenario)) lux = 1500f;
                else if ("SUNLIGHT".equals(scenario)) lux = 38000f;
                else lux = 180f;
                lux = lux * (1f + 0.02f * noise(seed, t, 9));
                if (maxRange > 0f && lux > maxRange) lux = maxRange;
                put(out, 0, Math.max(0f, lux));
                return true;
            }
            case TYPE_PROXIMITY: {
                boolean near = "NEAR".equals(scenarios.proximity);
                put(out, 0, near ? 0f : (maxRange > 0f ? maxRange : 5f));
                return true;
            }
            default:
                return false;
        }
    }
}
