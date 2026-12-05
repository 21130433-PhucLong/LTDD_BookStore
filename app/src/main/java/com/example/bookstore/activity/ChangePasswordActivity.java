package com.example.bookstore.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bookstore.R;
import com.example.bookstore.util.AuthHelper;
import com.example.bookstore.util.UiUtil;
import com.example.bookstore.util.ValidationUtil;
import com.example.bookstore.util.WindowUtil;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseUser;

public class ChangePasswordActivity extends AppCompatActivity {

    private TextInputLayout tilOld;
    private TextInputLayout tilNew;
    private TextInputLayout tilConfirm;
    private EditText edtOld;
    private EditText edtNew;
    private EditText edtConfirm;
    private View btnSave;

    private FirebaseUser firebaseUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseUser = AuthHelper.auth().getCurrentUser();
        // Tài khoản chỉ đăng nhập bằng Google thì không có mật khẩu để đổi
        if (firebaseUser == null || !AuthHelper.hasPasswordProvider(firebaseUser)) {
            Toast.makeText(this, R.string.msg_google_only_account, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_change_password);
        WindowUtil.applySystemBarsPadding(findViewById(R.id.main), false);
        WindowUtil.applyBottomInsetPadding(findViewById(R.id.contentLayout));
        UiUtil.setupBackToolbar(this, R.string.title_change_password);

        tilOld = findViewById(R.id.tilOld);
        tilNew = findViewById(R.id.tilNew);
        tilConfirm = findViewById(R.id.tilConfirm);
        edtOld = findViewById(R.id.edtOld);
        edtNew = findViewById(R.id.edtNew);
        edtConfirm = findViewById(R.id.edtConfirm);
        btnSave = findViewById(R.id.btnSave);

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                changePassword();
            }
        });
    }

    private void changePassword() {
        tilOld.setError(null);
        tilNew.setError(null);
        tilConfirm.setError(null);

        String oldPassword = edtOld.getText().toString();
        final String newPassword = edtNew.getText().toString();
        String confirm = edtConfirm.getText().toString();

        if (oldPassword.isEmpty()) {
            tilOld.setError(getString(R.string.error_password_empty));
            edtOld.requestFocus();
            return;
        }
        if (!ValidationUtil.isValidPassword(newPassword)) {
            tilNew.setError(getString(R.string.error_password_short));
            edtNew.requestFocus();
            return;
        }
        if (newPassword.equals(oldPassword)) {
            tilNew.setError(getString(R.string.error_same_password));
            edtNew.requestFocus();
            return;
        }
        if (!newPassword.equals(confirm)) {
            tilConfirm.setError(getString(R.string.error_confirm_not_match));
            edtConfirm.requestFocus();
            return;
        }

        btnSave.setEnabled(false);
        // Bước 1: xác thực lại bằng mật khẩu hiện tại (Firebase yêu cầu cho thao tác nhạy cảm)
        AuthCredential credential = EmailAuthProvider.getCredential(firebaseUser.getEmail(), oldPassword);
        firebaseUser.reauthenticate(credential).addOnCompleteListener(this, new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                if (!task.isSuccessful()) {
                    btnSave.setEnabled(true);
                    if (task.getException() instanceof FirebaseNetworkException) {
                        Toast.makeText(ChangePasswordActivity.this, R.string.auth_error_network,
                                Toast.LENGTH_LONG).show();
                    } else {
                        tilOld.setError(getString(R.string.error_wrong_password));
                        edtOld.requestFocus();
                    }
                    return;
                }
                // Bước 2: cập nhật mật khẩu mới
                updatePassword(newPassword);
            }
        });
    }

    private void updatePassword(String newPassword) {
        firebaseUser.updatePassword(newPassword).addOnCompleteListener(this, new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                btnSave.setEnabled(true);
                if (task.isSuccessful()) {
                    Toast.makeText(ChangePasswordActivity.this, R.string.msg_password_changed,
                            Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(ChangePasswordActivity.this,
                            AuthHelper.toMessage(ChangePasswordActivity.this, task.getException()),
                            Toast.LENGTH_LONG).show();
                }
            }
        });
    }
}