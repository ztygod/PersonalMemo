package com.example.personalmemo;

import android.app.Activity;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.example.personalmemo.data.LocalAccountStore;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 首次启动注册本机账号，此后使用同一个账号登录。 */
public final class LoginActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private LocalAccountStore accounts;
    private EditText usernameInput;
    private EditText passwordInput;
    private EditText confirmInput;
    private TextView heading;
    private TextView status;
    private Button submit;
    private Button retry;
    private boolean registering;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (LoginSession.isSignedIn()) {
            LoginSession.signIn(this);
            return;
        }
        setContentView(R.layout.activity_login);
        accounts = new LocalAccountStore(this);
        usernameInput = findViewById(R.id.login_username);
        passwordInput = findViewById(R.id.login_password);
        confirmInput = findViewById(R.id.login_confirm_password);
        heading = findViewById(R.id.login_heading);
        status = findViewById(R.id.login_status);
        submit = findViewById(R.id.login_submit);
        retry = findViewById(R.id.login_retry);
        submit.setOnClickListener(view -> submitCredentials());
        retry.setOnClickListener(view -> loadAccountState());
        loadAccountState();
    }

    private void loadAccountState() {
        submit.setEnabled(false);
        retry.setVisibility(View.GONE);
        status.setText(R.string.login_loading);
        worker.execute(() -> {
            try {
                boolean hasAccount = accounts.hasAccount();
                updateUi(() -> showForm(!hasAccount));
            } catch (SQLiteException exception) {
                updateUi(() -> {
                    status.setText(R.string.login_database_error);
                    retry.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void showForm(boolean registration) {
        registering = registration;
        heading.setText(registration ? R.string.register_title : R.string.login_title);
        submit.setText(registration ? R.string.register_action : R.string.login_action);
        confirmInput.setVisibility(registration ? View.VISIBLE : View.GONE);
        passwordInput.setImeOptions(registration ? EditorInfo.IME_ACTION_NEXT : EditorInfo.IME_ACTION_DONE);
        status.setText(registration ? R.string.register_help : R.string.login_help);
        submit.setEnabled(true);
    }

    private void submitCredentials() {
        String username = usernameInput.getText().toString().trim();
        CharSequence passwordText = passwordInput.getText();
        if (username.isEmpty()) {
            usernameInput.setError(getString(R.string.login_username_required));
            usernameInput.requestFocus();
            return;
        }
        if (passwordText.length() == 0 || (registering && passwordText.length() < 8)) {
            passwordInput.setError(getString(registering
                    ? R.string.register_password_short : R.string.login_password_required));
            passwordInput.requestFocus();
            return;
        }
        if (registering && !TextUtils.equals(passwordText, confirmInput.getText())) {
            confirmInput.setError(getString(R.string.register_password_mismatch));
            confirmInput.requestFocus();
            return;
        }

        char[] password = new char[passwordText.length()];
        TextUtils.getChars(passwordText, 0, passwordText.length(), password, 0);
        boolean registration = registering;
        passwordInput.setText(null);
        confirmInput.setText(null);
        status.setText(R.string.login_checking);
        submit.setEnabled(false);
        worker.execute(() -> checkCredentials(username, password, registration));
    }

    private void checkCredentials(String username, char[] password, boolean registration) {
        try {
            boolean success = registration
                    ? accounts.register(username, password)
                    : accounts.authenticate(username, password);
            updateUi(() -> {
                if (success) {
                    LoginSession.signIn(this);
                } else if (registration) {
                    showForm(false);
                    status.setText(R.string.register_account_exists);
                } else {
                    showError(R.string.login_invalid_credentials);
                }
            });
        } catch (GeneralSecurityException | SQLiteException exception) {
            updateUi(() -> showError(R.string.login_database_error));
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void showError(int message) {
        status.setText(message);
        submit.setEnabled(true);
        passwordInput.requestFocus();
    }

    private void updateUi(Runnable action) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                action.run();
            }
        });
    }

    @Override
    protected void onDestroy() {
        worker.shutdown();
        super.onDestroy();
    }
}
