package top.niunaijun.blackbox.core.system.location;

public class LocationRecord {
    public final String packageName;
    public final int userId;
    public final String provider;

    public LocationRecord(String packageName, int userId, String provider) {
        this.packageName = packageName;
        this.userId = userId;
        this.provider = provider;
    }
}
