package com.discord.socialsdk.rpc;

/** Minimal Binder interface matching Discord Android's RPC service. */
public interface IDiscordRpcService extends android.os.IInterface {
    String DESCRIPTOR = "com.discord.socialsdk.rpc.IDiscordRpcService";

    IDiscordRpcConnection connect(long applicationId, String rpcVersion, IDiscordRpcCallback callback)
            throws android.os.RemoteException;

    abstract class Stub extends android.os.Binder implements IDiscordRpcService {
        static final int TRANSACTION_connect = android.os.IBinder.FIRST_CALL_TRANSACTION;

        public Stub() {
            attachInterface(this, DESCRIPTOR);
        }

        public static IDiscordRpcService asInterface(android.os.IBinder obj) {
            if (obj == null) return null;
            android.os.IInterface local = obj.queryLocalInterface(DESCRIPTOR);
            return local instanceof IDiscordRpcService ? (IDiscordRpcService) local : new Proxy(obj);
        }

        @Override
        public android.os.IBinder asBinder() {
            return this;
        }

        @Override
        public boolean onTransact(int code, android.os.Parcel data, android.os.Parcel reply, int flags)
                throws android.os.RemoteException {
            if (code == TRANSACTION_connect) {
                data.enforceInterface(DESCRIPTOR);
                long applicationId = data.readLong();
                String rpcVersion = data.readString();
                IDiscordRpcCallback callback = IDiscordRpcCallback.Stub.asInterface(data.readStrongBinder());
                IDiscordRpcConnection result = connect(applicationId, rpcVersion, callback);
                reply.writeNoException();
                reply.writeStrongBinder(result == null ? null : result.asBinder());
                return true;
            }
            if (code == INTERFACE_TRANSACTION) {
                reply.writeString(DESCRIPTOR);
                return true;
            }
            return super.onTransact(code, data, reply, flags);
        }

        private static final class Proxy implements IDiscordRpcService {
            private final android.os.IBinder remote;

            Proxy(android.os.IBinder remote) {
                this.remote = remote;
            }

            @Override
            public android.os.IBinder asBinder() {
                return remote;
            }

            @Override
            public IDiscordRpcConnection connect(long applicationId, String rpcVersion, IDiscordRpcCallback callback)
                    throws android.os.RemoteException {
                android.os.Parcel data = android.os.Parcel.obtain();
                android.os.Parcel reply = android.os.Parcel.obtain();
                try {
                    data.writeInterfaceToken(DESCRIPTOR);
                    data.writeLong(applicationId);
                    data.writeString(rpcVersion);
                    data.writeStrongBinder(callback == null ? null : callback.asBinder());
                    remote.transact(TRANSACTION_connect, data, reply, 0);
                    reply.readException();
                    return IDiscordRpcConnection.Stub.asInterface(reply.readStrongBinder());
                } finally {
                    reply.recycle();
                    data.recycle();
                }
            }
        }
    }
}
