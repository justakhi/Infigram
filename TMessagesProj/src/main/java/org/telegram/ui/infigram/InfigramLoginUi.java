package org.telegram.ui.infigram;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SizeNotifierFrameLayout;
import org.telegram.ui.LanguageSelectActivity;

/**
 * Minimal, upstream-safe UI hooks for Infigram pre-login screens.
 */
public final class InfigramLoginUi {

    private InfigramLoginUi() {
    }

    public static CharSequence getIntroPage1Title(Context context) {
        return context.getString(com.infigram.features.R.string.infigram_intro_title);
    }

    public static String getIntroPage1Message(Context context) {
        return context.getString(com.infigram.features.R.string.infigram_intro_subtitle);
    }

    public static void brandIntroMessages(CharSequence[] messages) {
        if (messages == null) {
            return;
        }
        for (int i = 1; i < messages.length; i++) {
            if (messages[i] == null) {
                continue;
            }
            String s = messages[i].toString();
            if (s.contains("Telegram")) {
                if (messages[i] instanceof SpannableStringBuilder) {
                    SpannableStringBuilder ssb = (SpannableStringBuilder) messages[i];
                    int idx;
                    while ((idx = ssb.toString().indexOf("Telegram")) >= 0) {
                        ssb.replace(idx, idx + "Telegram".length(), "Infigram");
                    }
                } else {
                    messages[i] = s.replace("Telegram", "Infigram");
                }
            }
        }
    }

    public static LinearLayout attachLoginTopBar(
            BaseFragment fragment,
            SizeNotifierFrameLayout root,
            int currentAccount,
            InfigramBotLoginActivity.AuthCallback authCallback
    ) {
        Context context = root.getContext();
        LinearLayout bar = new LinearLayout(context);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);

        ImageView langButton = createTopIcon(context, R.drawable.msg_language, v ->
                fragment.presentFragment(new LanguageSelectActivity()));
        bar.addView(langButton, LayoutHelper.createLinear(32, 32, 0, 0, 6, 0));

        ImageView qrButton = createTopIcon(context, R.drawable.msg_qrcode, v ->
                new InfigramQrLoginSheet(context, currentAccount, authCallback).show());
        bar.addView(qrButton, LayoutHelper.createLinear(32, 32, 0, 0, 0, 0));

        root.addView(bar, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 32, Gravity.RIGHT | Gravity.TOP, 16, 16, 54, 0));
        return bar;
    }

    public static void updateTopBarMargin(LinearLayout bar, int statusBarHeight) {
        if (bar != null) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) bar.getLayoutParams();
            int target = dp(16) + statusBarHeight;
            if (lp.topMargin != target) {
                lp.topMargin = target;
                bar.requestLayout();
            }
        }
    }

    private static ImageView createTopIcon(Context context, int resId, View.OnClickListener listener) {
        ImageView iv = new ImageView(context);
        iv.setImageResource(resId);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = dp(4);
        iv.setPadding(pad, pad, pad, pad);
        iv.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), PorterDuff.Mode.SRC_IN));
        iv.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector), 1));
        iv.setOnClickListener(listener);
        return iv;
    }

    public static void attachPhoneViewExtras(
            LinearLayout phoneView,
            BaseFragment fragment,
            InfigramBotLoginActivity.AuthCallback authCallback
    ) {
        Context context = phoneView.getContext();

        TextView botLoginLink = new TextView(context);
        botLoginLink.setText(context.getString(com.infigram.features.R.string.infigram_login_bot_token));
        botLoginLink.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));
        botLoginLink.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        botLoginLink.setTypeface(AndroidUtilities.bold());
        botLoginLink.setPadding(dp(4), dp(8), dp(4), dp(6));
        botLoginLink.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector), 2));
        botLoginLink.setOnClickListener(v ->
                fragment.presentFragment(new InfigramBotLoginActivity(authCallback)));
        phoneView.addView(botLoginLink, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, 28, 6, 16, 2));

        String notice = context.getString(com.infigram.features.R.string.infigram_privacy_notice);
        SpannableStringBuilder ssb = new SpannableStringBuilder(notice);
        String target = "Privacy Policy";
        int idx = notice.indexOf(target);
        if (idx >= 0) {
            ssb.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View widget) {
                    showPrivacyDialog(context);
                }

                @Override
                public void updateDrawState(@NonNull TextPaint ds) {
                    super.updateDrawState(ds);
                    ds.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));
                    ds.setUnderlineText(false);
                }
            }, idx, idx + target.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        TextView privacyView = new TextView(context);
        privacyView.setText(ssb);
        privacyView.setMovementMethod(LinkMovementMethod.getInstance());
        privacyView.setHighlightColor(0x00000000);
        privacyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText6));
        privacyView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        phoneView.addView(privacyView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, 32, 4, 32, 12));
    }

    private static void showPrivacyDialog(Context context) {
        new AlertDialog.Builder(context)
                .setTitle(context.getString(com.infigram.features.R.string.infigram_privacy_title))
                .setMessage(context.getString(com.infigram.features.R.string.infigram_privacy_body))
                .setPositiveButton(LocaleController.getString(R.string.OK), null)
                .show();
    }

    public static boolean handleLogoutIfBot(BaseFragment fragment) {
        if (fragment == null || fragment.getParentActivity() == null) {
            return false;
        }
        int account = fragment.getCurrentAccount();
        org.telegram.tgnet.TLRPC.User user = org.telegram.messenger.UserConfig.getInstance(account).getCurrentUser();
        if (user == null || !user.bot) {
            return false;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(fragment.getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.LogOut));
        builder.setMessage(LocaleController.getString(R.string.AreYouSureLogout));
        builder.setPositiveButton(LocaleController.getString(R.string.LogOut), (dialogInterface, i) ->
                org.telegram.messenger.MessagesController.getInstance(account).performLogout(1));
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        AlertDialog dialog = builder.create();
        fragment.showDialog(dialog);
        TextView button = (TextView) dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE);
        if (button != null) {
            button.setTextColor(Theme.getColor(Theme.key_text_RedBold));
        }
        return true;
    }
}
