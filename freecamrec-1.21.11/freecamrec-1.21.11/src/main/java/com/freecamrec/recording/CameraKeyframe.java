package com.freecamrec.recording;

public class CameraKeyframe {
    public double x;
    public double y;
    public double z;
    public float yaw;
    public float pitch;
    public long timeMs;

    public CameraKeyframe() {}

    public CameraKeyframe(double x, double y, double z, float yaw, float pitch, long timeMs) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.timeMs = timeMs;
    }
}
