package com.discord.socialsdk.rpc;

import com.discord.socialsdk.rpc.IDiscordRpcCallback;
import com.discord.socialsdk.rpc.IDiscordRpcConnection;

interface IDiscordRpcService {
    /** Returns null when Discord rejects the application or RPC handshake. */
    IDiscordRpcConnection connect(long applicationId, String rpcVersion, IDiscordRpcCallback callback);
}
