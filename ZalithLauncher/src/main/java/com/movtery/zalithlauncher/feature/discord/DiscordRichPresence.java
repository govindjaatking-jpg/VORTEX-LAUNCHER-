package com.movtery.zalithlauncher.feature.discord;

import android.app.Activity;
import android.content.pm.PackageManager;

import com.movtery.zalithlauncher.feature.log.Logging;
import com.movtery.zalithlauncher.setting.AllSettings;

/**
 * Opt-in Discord Rich Presence. No SDK class is touched until a valid Application
 * ID has been saved and Discord is installed, keeping normal launches independent
 * of the optional native integration.
 */
public final class DiscordRichPresence {
    private static DiscordRpcBridge bridge;

    private DiscordRichPresence() {}

    public static synchronized boolean isConfigured() {
        return !AllSettings.getDiscordApplicationId().getValue().trim().isEmpty();
    }

    public static synchronized void start(Activity activity, String details, String state) {
        if (activity == null) return;
        String rawId = AllSettings.getDiscordApplicationId().getValue().trim();
        if (!isValidApplicationId(rawId)) return;

        try {
            activity.getPackageManager().getPackageInfo("com.discord", 0);
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            Logging.i("DiscordRpc", "Discord is not installed; Rich Presence skipped.");
            return;
        }

        stop();
        try {
            DiscordRpcBridge newBridge = new DiscordRpcBridge();
            newBridge.start(activity, Long.parseLong(rawId), details, state);
            bridge = newBridge;
        } catch (Throwable throwable) {
            // LinkageError and native SDK failures must never prevent Minecraft from starting.
            bridge = null;
            Logging.e("DiscordRpc", "Discord Rich Presence is unavailable", throwable);
        }
    }

    public static synchronized void stop() {
        DiscordRpcBridge oldBridge = bridge;
        bridge = null;
        if (oldBridge != null) {
            try {
                oldBridge.stop();
            } catch (Throwable throwable) {
                Logging.w("DiscordRpc", "Failed to stop Discord Rich Presence cleanly", throwable);
            }
        }
    }

    private static boolean isValidApplicationId(String value) {
        if (value.length() < 17 || value.length() > 20) return false;
        try {
            return Long.parseLong(value) > 0L;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
