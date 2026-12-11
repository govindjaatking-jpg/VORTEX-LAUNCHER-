package com.movtery.zalithlauncher.feature.discord;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.RemoteException;

import com.discord.socialsdk.rpc.IDiscordRpcCallback;
import com.discord.socialsdk.rpc.IDiscordRpcConnection;
import com.discord.socialsdk.rpc.IDiscordRpcService;
import com.movtery.zalithlauncher.feature.log.Logging;

import org.json.JSONObject;

import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Small, crash-safe wrapper around Discord Android's RPC Binder service.
 *
 * <p>The wire format matches Discord's desktop RPC protocol. The important
 * Android details are: wait for {@code READY} when possible, publish with
 * {@code pid: 0} (the official Android SDK does the same), and keep every
 * Binder call off the launcher/game startup thread.</p>
 */
final class DiscordRpcBridge {
    private static final String TAG = "DiscordRpc";
    private static final String RPC_ACTION = "com.discord.socialsdk.rpc.IDiscordRpcService";
    private static final String RPC_VERSION = "1";
    private static final long FIRST_FRAME_DELAY_MS = 1200L;
    private static final long FRAME_RETRY_DELAY_MS = 3000L;
    private static final long RECONNECT_DELAY_MS = 2500L;
    private static final int MAX_FRAME_ATTEMPTS = 5;
    private static final int MAX_RECONNECTS = 2;
    private static final String[] DISCORD_PACKAGES = {
            "com.discord", "com.discord.canary", "com.discord.ptb", "com.discord.debug"
    };

    private final Context appContext;
    private final long applicationId;
    private final String activityFrame;
    private final String clearFrame;
    private final String nonce = UUID.randomUUID().toString();
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "VortexDiscordRpc");
        thread.setDaemon(true);
        return thread;
    });

    // All mutable state below is confined to the worker thread.
    private boolean started;
    private boolean stopped;
    private boolean bound;
    private boolean ready;
    private boolean acknowledged;
    private int frameAttempts;
    private int reconnects;
    private IDiscordRpcConnection connection;
    private IDiscordRpcCallback callback;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder serviceBinder) {
            post(() -> {
                if (stopped || connection != null || serviceBinder == null) return;
                try {
                    IDiscordRpcService service = IDiscordRpcService.Stub.asInterface(serviceBinder);
                    callback = new RpcCallback();
                    connection = service.connect(applicationId, RPC_VERSION, callback);
                    if (connection == null) {
                        Logging.w(TAG, "Discord rejected the RPC handshake; check the Application ID.");
                        teardown(false);
                    } else {
                        Logging.i(TAG, "Connected to Discord Android RPC.");
                        // READY normally arrives immediately. This fallback also supports
                        // Discord builds that accept SET_ACTIVITY without a READY frame.
                        schedule(DiscordRpcBridge.this::sendFrameWhenReady, FIRST_FRAME_DELAY_MS);
                    }
                } catch (Throwable throwable) {
                    Logging.w(TAG, "Discord RPC handshake failed", throwable);
                    teardown(false);
                    scheduleReconnect();
                }
            });
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            post(() -> {
                if (stopped) return;
                Logging.i(TAG, "Discord RPC service disconnected.");
                teardown(false);
                scheduleReconnect();
            });
        }

        @Override
        public void onBindingDied(ComponentName name) {
            post(() -> {
                if (stopped) return;
                teardown(false);
                scheduleReconnect();
            });
        }

        @Override
        public void onNullBinding(ComponentName name) {
            post(() -> {
                if (stopped) return;
                Logging.i(TAG, "Discord returned a null RPC binding.");
                teardown(false);
                scheduleReconnect();
            });
        }
    };

    DiscordRpcBridge(Context context, long applicationId, String details, String state) {
        this.appContext = context;
        this.applicationId = applicationId;
        this.activityFrame = buildActivityFrame(details, state);
        this.clearFrame = buildClearFrame();
    }

    void start() {
        post(() -> {
            if (started || stopped) return;
            started = true;
            connect();
        });
    }

    private void post(Runnable task) {
        try {
            worker.execute(task);
        } catch (RejectedExecutionException ignored) {
            // stop() won the race; no further Discord work is needed.
        }
    }

    private void schedule(Runnable task, long delayMs) {
        try {
            worker.schedule(task, delayMs, TimeUnit.MILLISECONDS);
        } catch (RejectedExecutionException ignored) {
            // stop() won the race; no further Discord work is needed.
        }
    }

    private void connect() {
        if (stopped) return;
        try {
            String packageName = findDiscordPackage();
            if (packageName == null) {
                Logging.i(TAG, "Discord Android RPC service is not installed; Rich Presence skipped.");
                return;
            }
            Intent intent = new Intent(RPC_ACTION).setPackage(packageName);
            bound = appContext.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
            if (!bound) {
                Logging.i(TAG, "Unable to bind to Discord Android RPC.");
                scheduleReconnect();
            }
        } catch (Throwable throwable) {
            Logging.w(TAG, "Unable to bind to Discord Android RPC", throwable);
            scheduleReconnect();
        }
    }

    private String findDiscordPackage() {
        for (String packageName : DISCORD_PACKAGES) {
            try {
                Intent intent = new Intent(RPC_ACTION).setPackage(packageName);
                if (appContext.getPackageManager().resolveService(intent, 0) != null) {
                    return packageName;
                }
            } catch (Throwable ignored) {
                // Try the next Discord channel.
            }
        }
        return null;
    }

    private void sendFrameWhenReady() {
        if (stopped || acknowledged || connection == null) return;
        frameAttempts++;
        try {
            if (!connection.asBinder().isBinderAlive()) throw new RemoteException("Discord binder is dead");
            connection.sendFrame(activityFrame);
            Logging.d(TAG, "Minecraft activity sent to Discord (attempt " + frameAttempts + ").");
        } catch (Throwable throwable) {
            Logging.w(TAG, "Discord did not accept the activity frame", throwable);
            teardown(false);
            scheduleReconnect();
            return;
        }

        if (frameAttempts < MAX_FRAME_ATTEMPTS) {
            schedule(this::sendFrameWhenReady, FRAME_RETRY_DELAY_MS);
        }
    }

    private void scheduleReconnect() {
        if (stopped || reconnects >= MAX_RECONNECTS) return;
        reconnects++;
        schedule(this::connect, RECONNECT_DELAY_MS);
    }

    private void teardown(boolean disconnect) {
        IDiscordRpcConnection oldConnection = connection;
        connection = null;
        callback = null;
        ready = false;
        if (disconnect && oldConnection != null) {
            try {
                oldConnection.disconnect();
            } catch (Throwable ignored) {
                // Best effort only.
            }
        }
        if (bound) {
            try {
                appContext.unbindService(serviceConnection);
            } catch (Throwable ignored) {
                // The service may already have gone away.
            }
            bound = false;
        }
    }

    synchronized void stop() {
        if (stopped) return;
        stopped = true;
        post(() -> {
            IDiscordRpcConnection oldConnection = connection;
            if (oldConnection != null) {
                try {
                    oldConnection.sendFrame(clearFrame);
                } catch (Throwable ignored) {
                    // Clearing is best effort; disconnect below still releases the binding.
                }
            }
            teardown(true);
        });
        worker.shutdown();
    }

    private String buildActivityFrame(String details, String state) {
        try {
            JSONObject activity = new JSONObject();
            activity.put("type", 0);
            activity.put("name", "Minecraft: Java Edition");
            activity.put("details", limit(details, 128, "Minecraft: Java Edition"));
            activity.put("state", limit(state, 128, "via VORTEX LAUNCHER"));
            activity.put("status_display_type", 0);
            activity.put("instance", true);
            activity.put("timestamps", new JSONObject().put("start", System.currentTimeMillis() / 1000L));

            JSONObject args = new JSONObject();
            // Discord's Android SDK uses 0 here; Android cannot inspect another
            // application's process and the local RPC service does not need it.
            args.put("pid", 0);
            args.put("activity", activity);

            return new JSONObject()
                    .put("cmd", "SET_ACTIVITY")
                    .put("args", args)
                    .put("nonce", nonce)
                    .toString();
        } catch (Throwable throwable) {
            Logging.e(TAG, "Unable to build the Discord activity frame", throwable);
            return null;
        }
    }

    private String buildClearFrame() {
        try {
            JSONObject args = new JSONObject();
            args.put("pid", 0);
            args.put("activity", JSONObject.NULL);
            return new JSONObject()
                    .put("cmd", "SET_ACTIVITY")
                    .put("args", args)
                    .put("nonce", UUID.randomUUID().toString())
                    .toString();
        } catch (Throwable throwable) {
            Logging.e(TAG, "Unable to build the Discord clear frame", throwable);
            return null;
        }
    }

    private static String limit(String value, int maxLength, String fallback) {
        String text = value == null || value.trim().isEmpty() ? fallback : value.trim();
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    private final class RpcCallback extends IDiscordRpcCallback.Stub {
        @Override
        public void onFrame(String frame) {
            post(() -> {
                if (stopped || frame == null) return;
                try {
                    JSONObject json = new JSONObject(frame);
                    String event = json.optString("evt");
                    if ("READY".equals(event)) {
                        ready = true;
                        Logging.i(TAG, "Discord RPC is ready.");
                        sendFrameWhenReady();
                        return;
                    }
                    if ("SET_ACTIVITY".equals(json.optString("cmd"))
                            && nonce.equals(json.optString("nonce"))) {
                        acknowledged = true;
                        Logging.i(TAG, "Discord accepted the Minecraft activity.");
                        return;
                    }
                    if ("ERROR".equals(event)) {
                        JSONObject data = json.optJSONObject("data");
                        int code = data == null ? -1 : data.optInt("code", -1);
                        String message = data == null ? "" : data.optString("message", "");
                        Logging.w(TAG, "Discord RPC error " + code + ": " + message);
                    }
                } catch (Throwable throwable) {
                    Logging.d(TAG, "Ignoring an unrecognized Discord RPC frame.");
                }
            });
        }

        @Override
        public void onClose(int code, String reason) {
            post(() -> {
                if (stopped) return;
                Logging.i(TAG, "Discord closed RPC: " + code + " " + reason);
                teardown(false);
                scheduleReconnect();
            });
        }
    }
}
