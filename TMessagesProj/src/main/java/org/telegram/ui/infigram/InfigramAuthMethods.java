package org.telegram.ui.infigram;

import org.telegram.tgnet.InputSerializedData;
import org.telegram.tgnet.OutputSerializedData;
import org.telegram.tgnet.TLMethod;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

/**
 * Telegram MTProto auth methods used by Infigram pre-login flows (Bot Token & QR Login).
 */
public final class InfigramAuthMethods {

    private InfigramAuthMethods() {
    }

    public static class TL_auth_importBotAuthorization extends TLMethod<TLRPC.auth_Authorization> {
        public static final int constructor = 0x67a3ff2c;

        public int flags;
        public int api_id;
        public String api_hash;
        public String bot_auth_token;

        @Override
        public TLRPC.auth_Authorization deserializeResponseT(InputSerializedData stream, int constructor, boolean exception) {
            return TLRPC.auth_Authorization.TLdeserialize(stream, constructor, exception);
        }

        @Override
        public void serializeToStream(OutputSerializedData stream) {
            stream.writeInt32(constructor);
            stream.writeInt32(flags);
            stream.writeInt32(api_id);
            stream.writeString(api_hash);
            stream.writeString(bot_auth_token);
        }
    }

    public static class TL_auth_exportLoginToken extends TLMethod<TLRPC.auth_LoginToken> {
        public static final int constructor = 0xb7e085fe;

        public int api_id;
        public String api_hash;
        public ArrayList<Long> except_ids = new ArrayList<>();

        @Override
        public TLRPC.auth_LoginToken deserializeResponseT(InputSerializedData stream, int constructor, boolean exception) {
            return TLRPC.auth_LoginToken.TLdeserialize(stream, constructor, exception);
        }

        @Override
        public void serializeToStream(OutputSerializedData stream) {
            stream.writeInt32(constructor);
            stream.writeInt32(api_id);
            stream.writeString(api_hash);
            stream.writeInt32(0x1cb5c415); // Vector
            int count = except_ids.size();
            stream.writeInt32(count);
            for (int i = 0; i < count; i++) {
                stream.writeInt64(except_ids.get(i));
            }
        }
    }

    public static class TL_auth_importLoginToken extends TLMethod<TLRPC.auth_LoginToken> {
        public static final int constructor = 0x95ac5ce4;

        public byte[] token;

        @Override
        public TLRPC.auth_LoginToken deserializeResponseT(InputSerializedData stream, int constructor, boolean exception) {
            return TLRPC.auth_LoginToken.TLdeserialize(stream, constructor, exception);
        }

        @Override
        public void serializeToStream(OutputSerializedData stream) {
            stream.writeInt32(constructor);
            stream.writeByteArray(token);
        }
    }
}
