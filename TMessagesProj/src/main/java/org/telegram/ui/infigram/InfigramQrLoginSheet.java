package org.telegram.ui.infigram;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RadialProgressView;

import java.util.EnumMap;
import java.util.Map;

/**
 * Clean native QR Login BottomSheet using Telegram's auth.exportLoginToken.
 */
public class InfigramQrLoginSheet extends BottomSheet {

    private final int currentAccount;
    private final InfigramBotLoginActivity.AuthCallback authCallback;
    private final ImageView qrImageView;
    private final RadialProgressView progressView;
    private final Runnable pollRunnable = this::requestLoginToken;
    private boolean dismissed;

    public InfigramQrLoginSheet(Context context, int currentAccount, InfigramBotLoginActivity.AuthCallback authCallback) {
        super(context, false);
        this.currentAccount = currentAccount;
        this.authCallback = authCallback;

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(dp(24), dp(16), dp(24), dp(24));

        TextView titleView = new TextView(context);
        titleView.setText(context.getString(com.infigram.features.R.string.infigram_qr_login_title));
        titleView.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setGravity(Gravity.CENTER);
        container.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 8));

        TextView subtitleView = new TextView(context);
        subtitleView.setText(context.getString(com.infigram.features.R.string.infigram_qr_login_subtitle));
        subtitleView.setTextColor(Theme.getColor(Theme.key_dialogTextGray3));
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        subtitleView.setGravity(Gravity.CENTER);
        container.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 20));

        FrameLayout qrFrame = new FrameLayout(context);
        qrFrame.setBackground(Theme.createRoundRectDrawable(dp(16), Color.WHITE));
        qrFrame.setPadding(dp(14), dp(14), dp(14), dp(14));
        container.addView(qrFrame, LayoutHelper.createLinear(236, 236, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 12));

        qrImageView = new ImageView(context);
        qrImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qrFrame.addView(qrImageView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        progressView = new RadialProgressView(context);
        progressView.setSize(dp(32));
        progressView.setProgressColor(Theme.getColor(Theme.key_dialogTextBlue));
        qrFrame.addView(progressView, LayoutHelper.createFrame(36, 36, Gravity.CENTER));

        setCustomView(container);
        requestLoginToken();
    }

    private void requestLoginToken() {
        if (dismissed) {
            return;
        }
        InfigramAuthMethods.TL_auth_exportLoginToken req = new InfigramAuthMethods.TL_auth_exportLoginToken();
        req.api_id = BuildVars.APP_ID;
        req.api_hash = BuildVars.APP_HASH;

        ConnectionsManager.getInstance(currentAccount).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (dismissed) {
                return;
            }
            if (error != null) {
                AndroidUtilities.runOnUIThread(pollRunnable, 3000);
                return;
            }
            if (response instanceof TLRPC.TL_auth_loginToken) {
                TLRPC.TL_auth_loginToken tokenRes = (TLRPC.TL_auth_loginToken) response;
                String encoded = Base64.encodeToString(tokenRes.token, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
                renderQrBitmap("tg://login?token=" + encoded);
                AndroidUtilities.runOnUIThread(pollRunnable, 2500);
            } else if (response instanceof TLRPC.TL_auth_loginTokenMigrateTo) {
                TLRPC.TL_auth_loginTokenMigrateTo migrate = (TLRPC.TL_auth_loginTokenMigrateTo) response;
                InfigramAuthMethods.TL_auth_importLoginToken importReq = new InfigramAuthMethods.TL_auth_importLoginToken();
                importReq.token = migrate.token;
                ConnectionsManager.getInstance(currentAccount).sendRequest(importReq, (res2, err2) -> AndroidUtilities.runOnUIThread(() -> {
                    if (dismissed) {
                        return;
                    }
                    if (res2 instanceof TLRPC.TL_auth_loginTokenSuccess) {
                        handleTokenSuccess((TLRPC.TL_auth_loginTokenSuccess) res2);
                    } else {
                        AndroidUtilities.runOnUIThread(pollRunnable, 2000);
                    }
                }), null, null, ConnectionsManager.RequestFlagFailOnServerErrors | ConnectionsManager.RequestFlagWithoutLogin, migrate.dc_id, ConnectionsManager.ConnectionTypeGeneric, true);
            } else if (response instanceof TLRPC.TL_auth_loginTokenSuccess) {
                handleTokenSuccess((TLRPC.TL_auth_loginTokenSuccess) response);
            }
        }), ConnectionsManager.RequestFlagFailOnServerErrors | ConnectionsManager.RequestFlagWithoutLogin);
    }

    private void handleTokenSuccess(TLRPC.TL_auth_loginTokenSuccess success) {
        if (success.authorization instanceof TLRPC.TL_auth_authorization) {
            dismiss();
            if (authCallback != null) {
                authCallback.onAuthSuccess((TLRPC.TL_auth_authorization) success.authorization);
            }
        }
    }

    private void renderQrBitmap(String content) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 1);
            int size = dp(208);
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints);
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    bmp.setPixel(x, y, matrix.get(x, y) ? 0xFF141834 : Color.WHITE);
                }
            }
            Canvas canvas = new Canvas(bmp);
            Drawable badge = ContextCompat.getDrawable(getContext(), R.mipmap.ic_launcher_round);
            if (badge != null) {
                int badgeSize = (int) (size * 0.24f);
                int cx = size / 2;
                int cy = size / 2;
                Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                bgPaint.setColor(Color.WHITE);
                canvas.drawCircle(cx, cy, badgeSize * 0.58f, bgPaint);
                badge.setBounds(cx - badgeSize / 2, cy - badgeSize / 2, cx + badgeSize / 2, cy + badgeSize / 2);
                badge.draw(canvas);
            }
            qrImageView.setImageBitmap(bmp);
            progressView.setVisibility(View.GONE);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void dismiss() {
        dismissed = true;
        AndroidUtilities.cancelRunOnUIThread(pollRunnable);
        super.dismiss();
    }
}
