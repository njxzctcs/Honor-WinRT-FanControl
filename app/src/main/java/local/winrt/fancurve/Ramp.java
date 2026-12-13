package local.winrt.fancurve;

// Pure state machine. "now" is elapsed time, never a calendar timestamp.
final class Ramp {
    private int output = -1;
    private long started, downSince = -1;
    private boolean waitingForStop;
    long nextChange = -1;
    int requested;

    // A selected game is a fixed setting, independent of the temperature curve.
    int fixed(int gear,long now) {
        if (output<=0) started=now;
        nextChange=downSince=-1;
        requested=Math.max(1,Math.min(100,gear));
        return output=requested;
    }

    int update(Curve curve, int temperature, boolean hold, long now, boolean edited) {
        int want = curve.target(temperature, output > 0, hold);
        requested = want;
        nextChange = -1;
        if (edited) downSince = -1;
        // Starting, full speed and large increases have no waiting period.
        if (output <= 0 || want >= output) {
            downSince = -1;
            if (output <= 0 && want > 0) started = now;
            if (output <= 0 || want == 100 || want - output >= curve.band || output < curve.base)
                output = want;
            return output;
        }
        // The deadband never suppresses a request to stop.
        if (want > 0 && output - want < curve.band) {
            downSince = -1;
            return output;
        }
        // A stop needs its own continuous interval below the lower threshold.
        if (downSince < 0 || waitingForStop != (want == 0)) {
            waitingForStop = want == 0;
            downSince = now;
        }
        long ready = downSince + 1000L * curve.delay;
        if (now < ready) {
            nextChange = ready;
            return output;
        }
        if (want == 0 && now < started + 1000L * curve.minimum) {
            nextChange = started + 1000L * curve.minimum;
            output = Math.min(output, curve.base);
            return output;
        }
        downSince = -1;
        return output = want;
    }

    String reason(long now) {
        if (nextChange >= 0) {
            long seconds = Math.max(0, (nextChange - now + 999) / 1000);
            if (seconds == 0) return "等待复查温度";
            if (requested == 0) return "停转复查 · " + seconds + " 秒";
            return "降速复查 · " + seconds + " 秒";
        }
        return requested != output ? "小幅波动，保持档位" : "";
    }
}
