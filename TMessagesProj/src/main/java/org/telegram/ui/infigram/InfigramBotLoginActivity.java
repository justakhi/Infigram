package org.telegram.ui.infigram;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.OutlineTextContainerView;
import org.telegram.ui.Components.ProxyDrawable;
import org.telegram.ui.Components.RadialProgressView;
import org.telegram.ui.Components.TransformableLoginButtonView;
import org.telegram.ui.ProxyListActivity;

/**
 * Clean Telegram-native screen for signing in with a @BotFather bot token.
 */
public class InfigramBotLoginActivity extends BaseFragment {

    public interface AuthCallback {
        void onAuthSuccess(TLRPC.TL_auth_authorization auth);
    }

    private final AuthCallback authCallback;
    private EditTextBoldCursor tokenField;
    private OutlineTextContainerView tokenContainer;
    private FrameLayout floatingButton;
    private RadialProgressView progressView;
    private TransformableLoginButtonView nextIconView;
    private boolean requestInProgress;

    public InfigramBotLoginActivity(AuthCallback authCallback) {
        this.authCallback = authCallback;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        actionBar.setItemsColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), false);
        actionBar.setItemsBackgroundColor(Theme.getColor(Theme.key_actionBarWhiteSelector), false);
        actionBar.setTitleColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        actionBar.setCastShadows(false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == 1) {
                    presentFragment(new ProxyListActivity());
                }
            }
        });
        ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(1, new ProxyDrawable(context));

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        ScrollView scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        root.addView(scrollView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(24), dp(24), dp(96));
        scrollView.addView(content, LayoutHelper.createScroll(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));

        TextView titleView = new TextView(context);
        titleView.setText(context.getString(com.infigram.features.R.string.infigram_bot_token_title));
        titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setGravity(Gravity.CENTER_HORIZONTAL);
        content.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 8, 0, 8));

        TextView subtitleView = new TextView(context);
        subtitleView.setText(context.getString(com.infigram.features.R.string.infigram_bot_token_subtitle));
        subtitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText6));
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        subtitleView.setGravity(Gravity.CENTER_HORIZONTAL);
        content.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 24));

        tokenContainer = new OutlineTextContainerView(context);
        tokenContainer.setText(context.getString(com.infigram.features.R.string.infigram_bot_token_title));
        content.addView(tokenContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

        tokenField = new EditTextBoldCursor(context);
        tokenField.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        tokenField.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        tokenField.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        tokenField.setHint(context.getString(com.infigram.features.R.string.infigram_bot_token_hint));
        tokenField.setCursorColor(Theme.getColor(Theme.key_windowBackgroundWhiteInputFieldActivated));
        tokenField.setCursorSize(dp(20));
        tokenField.setCursorWidth(1.5f);
        tokenField.setBackground(null);
        tokenField.setSingleLine(true);
        tokenField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        tokenField.setImeOptions(EditorInfo.IME_ACTION_DONE);
        tokenField.setPadding(dp(16), dp(14), dp(16), dp(14));
        tokenField.setOnFocusChangeListener((v, hasFocus) -> tokenContainer.animateSelection(hasFocus ? 1f : 0f));
        tokenField.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitBotToken();
                return true;
            }
            return false;
        });
        tokenContainer.attachEditText(tokenField);
        tokenContainer.addView(tokenField, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        TextView phoneLoginLink = new TextView(context);
        phoneLoginLink.setText(context.getString(com.infigram.features.R.string.infigram_login_phone_number));
        phoneLoginLink.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4));
        phoneLoginLink.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        phoneLoginLink.setTypeface(AndroidUtilities.bold());
        phoneLoginLink.setPadding(dp(4), dp(6), dp(4), dp(6));
        phoneLoginLink.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector), 2));
        phoneLoginLink.setOnClickListener(v -> finishFragment());
        content.addView(phoneLoginLink, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT, 0, 0, 0, 14));

        TextView infoView = new TextView(context);
        infoView.setText(context.getString(com.infigram.features.R.string.infigram_bot_token_info));
        infoView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText6));
        infoView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        infoView.setLineSpacing(dp(3), 1f);
        content.addView(infoView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));

        floatingButton = new FrameLayout(context);
        floatingButton.setBackground(Theme.createSimpleSelectorCircleDrawable(
                dp(56),
                Theme.getColor(Theme.key_chats_actionBackground),
                Theme.getColor(Theme.key_chats_actionPressedBackground)
        ));
        floatingButton.setOnClickListener(v -> submitBotToken());

        nextIconView = new TransformableLoginButtonView(context);
        nextIconView.setTransformType(TransformableLoginButtonView.TRANSFORM_ARROW_CHECK);
        nextIconView.setProgress(0f);
        nextIconView.setColor(Theme.getColor(Theme.key_chats_actionIcon));
        floatingButton.addView(nextIconView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        progressView = new RadialProgressView(context);
        progressView.setSize(dp(22));
        progressView.setProgressColor(Theme.getColor(Theme.key_chats_actionIcon));
        progressView.setVisibility(View.GONE);
        floatingButton.addView(progressView, LayoutHelper.createFrame(28, 28, Gravity.CENTER));

        root.addView(floatingButton, LayoutHelper.createFrame(56, 56, Gravity.RIGHT | Gravity.BOTTOM, 0, 0, 20, 20));

        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (tokenField != null) {
            tokenField.requestFocus();
            AndroidUtilities.showKeyboard(tokenField);
        }
    }

    private void setLoading(boolean loading) {
        requestInProgress = loading;
        if (nextIconView != null) {
            nextIconView.setVisibility(loading ? View.GONE : View.VISIBLE);
        }
        if (progressView != null) {
            progressView.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    private void submitBotToken() {
        if (requestInProgress || tokenField == null || getParentActivity() == null) {
            return;
        }
        String token = tokenField.getText().toString().trim();
        if (TextUtils.isEmpty(token) || !token.contains(":")) {
            AndroidUtilities.shakeView(tokenContainer);
            showError(getParentActivity().getString(com.infigram.features.R.string.infigram_bot_token_empty));
            return;
        }
        setLoading(true);
        sendBotAuthRequest(token, ConnectionsManager.DEFAULT_DATACENTER_ID);
    }

    private void sendBotAuthRequest(String token, int datacenterId) {
        InfigramAuthMethods.TL_auth_importBotAuthorization req = new InfigramAuthMethods.TL_auth_importBotAuthorization();
        req.flags = 0;
        req.api_id = BuildVars.APP_ID;
        req.api_hash = BuildVars.APP_HASH;
        req.bot_auth_token = token;

        getConnectionsManager().sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (error != null) {
                if (error.text != null && (error.text.startsWith("PHONE_MIGRATE_") || error.text.startsWith("NETWORK_MIGRATE_"))) {
                    try {
                        int dcId = Integer.parseInt(error.text.replaceAll("\\D+", ""));
                        sendBotAuthRequest(token, dcId);
                        return;
                    } catch (Throwable ignored) {
                    }
                }
                setLoading(false);
                showError(error.text != null ? error.text : LocaleController.getString(R.string.ErrorOccurred));
                return;
            }
            setLoading(false);
            if (response instanceof TLRPC.TL_auth_authorization) {
                TLRPC.TL_auth_authorization auth = (TLRPC.TL_auth_authorization) response;
                removeSelfFromStack(true);
                if (authCallback != null) {
                    authCallback.onAuthSuccess(auth);
                }
            }
        }), null, null, ConnectionsManager.RequestFlagFailOnServerErrors | ConnectionsManager.RequestFlagWithoutLogin, datacenterId, ConnectionsManager.ConnectionTypeGeneric, true);
    }

    private void showError(String message) {
        if (getParentActivity() == null) {
            return;
        }
        new AlertDialog.Builder(getParentActivity())
                .setTitle(LocaleController.getString(R.string.AppName))
                .setMessage(message)
                .setPositiveButton(LocaleController.getString(R.string.OK), null)
                .show();
    }
}
