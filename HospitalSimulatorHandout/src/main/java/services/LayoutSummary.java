package services;

public class LayoutSummary {

    private  int locationCount;
    private int connectionCount;
    private String message;

    public LayoutSummary( int locationCount, int connectionCount, String message) {
        this.locationCount = locationCount;
        this.connectionCount = connectionCount;
        this.message = message;
    }

    public int getLocationCount() {
        return locationCount;
    }

    public int getConnectionCount() {
        return connectionCount;
    }

    public String getMessage() {
        return message;
    }

}