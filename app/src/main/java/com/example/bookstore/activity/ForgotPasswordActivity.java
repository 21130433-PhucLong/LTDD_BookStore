package com.example.bookstore.activity;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bookstore.R;
import com.example.bookstore.util.AuthHelper;
import com.example.bookstore.util.UiUtil;
import com.example.bookstore.util.ValidationUtil;
import com.example.bookstore.util.WindowUtil;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Quên mật khẩu: Firebase gửi email chứa liên kết để người dùng tự đặt lại mật khẩu mới.
 */
public class ForgotPasswordActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "email";

    private TextInputLayout tilEmail;
    private EditText edtEmail;
    private Button btnSend;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_forgot_password);
        WindowUtil.applySystemBarsPadding(findViewById(R.id.main), false);
        WindowUtil.applyBottomInsetPadding(findViewById(R.id.contentLayout));
        UiUtil.setupBackToolbar(this, R.string.title_forgot_password);

        tilEmail = findViewById(R.id.tilEmail);
        edtEmail = findViewById(R.id.edtEmail);
        btnSend = findViewById(R.id.btnSend);

        // Điền sẵn email nếu người dùng đã gõ ở màn hình đăng nhập
        if (savedInstanceState == null) {
            String email = getIntent().getStringExtra(EXTRA_EMAIL);
            if (email != null) {
                edtEmail.setText(email);
            }
        }

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendResetEmail();
            }
        });
    }

    private void sendResetEmail() {
        tilEmail.setError(null);
        String email = edtEmail.getText().toString().trim();

        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.error_email_empty));
            edtEmail.requestFocus();
            return;
        }
        if (!ValidationUtil.isValidEmail(email)) {
            tilEmail.setError(getString(R.string.error_email_invalid));
            edtEmail.requestFocus();
            return;
        }

        btnSend.setEnabled(false);
        AuthHelper.auth().sendPasswordResetEmail(email).addOnCompleteListener(this, new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                btnSend.setEnabled(true);
                if (task.isSuccessful()) {
                    // Thông báo trung tính: không cho biết email có tồn tại hay không
                    new AlertDialog.Builder(ForgotPasswordActivity.this)
                            .setMessage(R.string.msg_reset_sent)
                            .setPositiveButton(R.string.btn_close, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    finish();
                                }
                            })
                            .setCancelable(false)
                            .show();
                } else {
                    Toast.makeText(ForgotPasswordActivity.this,
                            AuthHelper.toMessage(ForgotPasswordActivity.this, task.getException()),
                            Toast.LENGTH_LONG).show();
                }
            }
        });
    }
}