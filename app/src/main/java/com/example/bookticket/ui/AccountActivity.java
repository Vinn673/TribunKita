package com.example.bookticket.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import com.example.bookticket.MainActivity;
import com.example.bookticket.R;
import com.example.bookticket.data.BookingStore;
import com.example.bookticket.data.online.OnlineBooking;
import com.example.bookticket.databinding.ActivityAccountBinding;

public class AccountActivity extends AppCompatActivity {
    private static final String PROFILE = "profile";
    private static final String CREATING_ACCOUNT = "creatingAccount";

    private ActivityAccountBinding binding;
    private OnlineBooking online;
    private boolean profile;
    private boolean creatingAccount;
    private boolean busy;

    public static boolean requireLogin(Activity activity) {
        if (OnlineBooking.configured() && OnlineBooking.get(activity).signedIn()) return false;
        openRoot(activity, AccountActivity.class);
        return true;
    }

    public static void openProfile(Activity activity) {
        activity.startActivity(new Intent(activity, AccountActivity.class).putExtra(PROFILE, true));
    }

    private static void openRoot(Activity activity, Class<?> destination) {
        activity.startActivity(new Intent(activity, destination)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityAccountBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        online = OnlineBooking.get(this);
        profile = getIntent().getBooleanExtra(PROFILE, false) && online.signedIn();
        creatingAccount = !profile && state != null && state.getBoolean(CREATING_ACCOUNT);
        if (profile) NativeNavigation.bind(this, binding.bottomNavigation, R.id.navAccount);

        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(view -> getOnBackPressedDispatcher().onBackPressed());
        binding.signIn.setOnClickListener(view -> submit());
        binding.signUp.setOnClickListener(view -> showForm(!creatingAccount, 0));
        binding.signOut.setOnClickListener(view -> signOut());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (busy) return;
                if (creatingAccount) showForm(false, 0);
                else finish();
            }
        });

        render();
        if (!OnlineBooking.configured()) {
            binding.status.setText(R.string.account_not_configured);
        } else if (!profile && !creatingAccount) {
            restoreSession();
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean(CREATING_ACCOUNT, creatingAccount);
        super.onSaveInstanceState(state);
    }

    private void restoreSession() {
        setBusy(true);
        BookingStore.IO.execute(() -> {
            boolean restored;
            try {
                restored = online.restoreSession();
            } catch (RuntimeException failure) {
                restored = false;
            }
            boolean signedIn = restored;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                setBusy(false);
                if (signedIn) openRoot(this, MainActivity.class);
                else if (online.signedIn()) binding.status.setText(R.string.online_error);
            });
        });
    }

    private void render() {
        binding.heading.setText(profile ? R.string.account : creatingAccount ? R.string.sign_up : R.string.sign_in);
        if (profile || creatingAccount) binding.toolbar.setNavigationIcon(R.drawable.ic_back);
        else binding.toolbar.setNavigationIcon(null);
        binding.credentials.setVisibility(profile ? View.GONE : View.VISIBLE);
        binding.signOut.setVisibility(profile ? View.VISIBLE : View.GONE);
        binding.bottomNavigation.getRoot().setVisibility(profile ? View.VISIBLE : View.GONE);
        binding.confirmPasswordLayout.setVisibility(creatingAccount ? View.VISIBLE : View.GONE);
        binding.signIn.setText(creatingAccount ? R.string.sign_up : R.string.sign_in);
        binding.signUp.setText(creatingAccount ? R.string.have_account : R.string.sign_up);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            binding.password.setAutofillHints(creatingAccount ? "newPassword" : "password");
        }
        updateButtons();
    }

    private void showForm(boolean signup, int notice) {
        creatingAccount = signup;
        binding.password.setText(null);
        binding.confirmPassword.setText(null);
        render();
        if (notice == 0) binding.status.setText(null);
        else binding.status.setText(notice);
    }

    private void submit() {
        String email = binding.email.getText().toString().trim();
        String password = binding.password.getText().toString();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches() || password.isEmpty()) {
            binding.status.setText(R.string.account_invalid_fields);
            return;
        }
        if (creatingAccount && !password.contentEquals(binding.confirmPassword.getText())) {
            binding.status.setText(R.string.account_password_mismatch);
            return;
        }

        boolean signup = creatingAccount;
        setBusy(true);
        BookingStore.IO.execute(() -> {
            try {
                int notice = 0;
                if (signup) {
                    notice = online.createAccount(email, password)
                            ? R.string.account_created : R.string.account_email_confirmation;
                } else {
                    online.signIn(email, password);
                }
                int result = notice;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false);
                    if (signup) showForm(false, result);
                    else openRoot(this, MainActivity.class);
                });
            } catch (RuntimeException failure) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false);
                    binding.status.setText(errorMessage(failure, signup));
                });
            }
        });
    }

    private int errorMessage(RuntimeException failure, boolean signup) {
        String code = failure.getMessage();
        if ("connection_failed".equals(code)) return R.string.online_error;
        if ("weak_password".equals(code)) return R.string.account_weak_password;
        if ("email_not_confirmed".equals(code)) return R.string.account_email_confirmation;
        if ("user_already_exists".equals(code) || "email_exists".equals(code)) return R.string.account_email_exists;
        return signup ? R.string.sign_up_failed : R.string.sign_in_failed;
    }

    private void signOut() {
        setBusy(true);
        BookingStore.IO.execute(() -> {
            try {
                online.signOut();
            } catch (RuntimeException ignored) {
                // The local session is cleared regardless of the network result.
            }
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) openRoot(this, AccountActivity.class);
            });
        });
    }

    private void setBusy(boolean value) {
        busy = value;
        updateButtons();
        if (busy) binding.status.setText(R.string.account_working);
        else binding.status.setText(null);
    }

    private void updateButtons() {
        boolean enabled = !busy && OnlineBooking.configured();
        binding.signIn.setEnabled(enabled);
        binding.signUp.setEnabled(enabled);
        binding.signOut.setEnabled(enabled);
        binding.email.setEnabled(enabled);
        binding.password.setEnabled(enabled);
        binding.confirmPassword.setEnabled(enabled);
    }
}
