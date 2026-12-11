package com.movtery.zalithlauncher.feature.discord;

import android.app.Activity;
import android.content.Context;

import com.movtery.zalithlauncher.feature.log.Logging;
import com.movtery.zalithlauncher.setting.AllSettings;

/**
 * Optional Discord Rich Presence using Discord Android's public RPC Binder
 * service. No native SDK, user token, OAuth flow or extra permission is used.
 *
 * Every operation is best-effort and asynchronous: Discord can never delay or
 * terminate Minecraft startup.
 */
public final class DiscordRichPresence {
    private static DiscordRpcBridge bridge;

    private DiscordRichPresence() {}

    public static synchronized boolean isConfigured() {
        return !AllSettings.getDiscordApplicationId().getValue().trim().isEmpty();
    }

    public static boolean isAvailable(Context context) {
        if (context == null) return false;
        String[] packages = {"com.discord", "com.discord.canary", "com.discord.ptb", "com.discord.debug"};
        for (String packageName : packages) {
            try {
                android.content.Intent intent = new android.content.Intent(
                        "com.discord.socialsdk.rpc.IDiscordRpcService"
                ).setPackage(packageName);
                if (context.getPackageManager().resolveService(intent, 0) != null) return true;
            } catch (Throwable ignored) {
                // Try the next Discord channel.
            }
        }
        return false;
    }

    public static synchronized void start(Activity activity, String details, String state) {
        if (activity == null) return;
        start(activity.getApplicationContext(), details, state);
    }

    public static synchronized void start(Context context, String details, String state) {
        if (context == null) return;
        String rawId = AllSettings.getDiscordApplicationId().getValue().trim();
        if (!isValidApplicationId(rawId)) return;

        stop();
        try {
            DiscordRpcBridge newBridge = new DiscordRpcBridge(
                    context.getApplicationContext(), Long.parseLong(rawId), details, state
            );
            bridge = newBridge;
            newBridge.start();
        } catch (Throwable throwable) {
            // Binder, JSON and OEM ROM failures must never prevent a game launch.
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
