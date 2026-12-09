package com.movtery.zalithlauncher.feature.discord;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;

import com.discord.socialsdk.DiscordRpcClient;
import com.discord.socialsdk.DiscordSocialSdkInit;
import com.movtery.zalithlauncher.feature.log.Logging;

import org.json.JSONObject;

import java.util.UUID;

/** Small lifecycle wrapper around the pinned Discord Social SDK RPC client. */
final class DiscordRpcBridge {
    private static final long FIRST_FRAME_DELAY_MS = 1200L;
    private static final long FRAME_RETRY_DELAY_MS = 3000L;
    private static final int MAX_FRAME_ATTEMPTS = 5;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable frameSender = this::sendFrameWhenReady;
    private DiscordRpcClient client;
    private String frame;
    private int frameAttempts;

    void start(Activity activity, long applicationId, String details, String state) {
        try {
            DiscordSocialSdkInit.setEngineActivity(activity);
            client = new DiscordRpcClient(applicationId);
            client.connect(Process.myPid());
            frame = buildFrame(details, state);
            frameAttempts = 0;
            handler.postDelayed(frameSender, FIRST_FRAME_DELAY_MS);
            Logging.i("DiscordRpc", "Rich Presence client started.");
        } catch (Throwable throwable) {
            Logging.e("DiscordRpc", "Unable to initialize Discord Rich Presence", throwable);
            stop();
        }
    }

    private void sendFrameWhenReady() {
        DiscordRpcClient currentClient = client;
        if (currentClient == null || frame == null) return;
        try {
            currentClient.sendFrame(frame);
            Logging.d("DiscordRpc", "Presence frame sent.");
        } catch (Throwable throwable) {
            Logging.w("DiscordRpc", "Presence frame was not accepted; Discord may still be connecting", throwable);
        }

        frameAttempts++;
        if (frameAttempts < MAX_FRAME_ATTEMPTS) {
            handler.postDelayed(frameSender, FRAME_RETRY_DELAY_MS);
        }
    }

    private static String buildFrame(String details, String state) {
        try {
            JSONObject activity = new JSONObject();
            activity.put("type", 0);
            activity.put("details", limit(details, 128, "Minecraft: Java Edition"));
            activity.put("state", limit(state, 128, "Playing with VORTEX LAUNCHER"));
            activity.put("timestamps", new JSONObject().put("start", System.currentTimeMillis()));

            return new JSONObject()
                    .put("cmd", "SET_ACTIVITY")
                    .put("nonce", UUID.randomUUID().toString())
                    .put("pid", Process.myPid())
                    .put("activity", activity)
                    .toString();
        } catch (Throwable throwable) {
            Logging.e("DiscordRpc", "Unable to build a presence frame", throwable);
            return null;
        }
    }

    private static String limit(String value, int maxLength, String fallback) {
        String text = value == null || value.trim().isEmpty() ? fallback : value.trim();
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    synchronized void stop() {
        handler.removeCallbacks(frameSender);
        DiscordRpcClient oldClient = client;
        client = null;
        frame = null;
        if (oldClient != null) {
            try {
                oldClient.disconnect();
            } catch (Throwable throwable) {
                Logging.w("DiscordRpc", "Discord disconnected with an SDK error", throwable);
            }
        }
    }
}
