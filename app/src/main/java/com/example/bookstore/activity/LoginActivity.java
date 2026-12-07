package com.example.bookstore.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bookstore.R;
import com.example.bookstore.util.AuthHelper;
import com.example.bookstore.util.ValidationUtil;
import com.example.bookstore.util.WindowUtil;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

//Màn hình đăng nhập: kiểm tra form, xác thực bằng Firebase, rồi nối với hồ sơ cục bộ.
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private EditText edtEmail;
    private EditText edtPassword;
    private CheckBox cbRemember;
    private Button btnLogin;
    private TextView tvForgotPassword;
    private TextView tvGoRegister;

    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        WindowUtil.applySystemBarsPadding(findViewById(R.id.main), true);

        auth = AuthHelper.auth();
        initViews();
        // Chỉ điền email khi mở mới, không điền lại sau khi xoay màn hình
        if (savedInstanceState == null) {
            showEmailFromRegister();
        }
        setEvents();
    }

    // Ánh xạ các view trong layout
    private void initViews() {
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        cbRemember = findViewById(R.id.cbRemember);
        btnLogin = findViewById(R.id.btnLogin);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        tvGoRegister = findViewById(R.id.tvGoRegister);
    }

    // Nhận email từ màn hình đăng ký (nếu có) để điền sẵn
    private void showEmailFromRegister() {
        String email = getIntent().getStringExtra("email");
        if (email != null) {
            edtEmail.setText(email);
            edtPassword.requestFocus();
            Toast.makeText(this, R.string.msg_register_success, Toast.LENGTH_LONG).show();
        }
    }

    private void setEvents() {
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleLogin();
            }
        });

        tvGoRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
            }
        });

        tvForgotPassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, ForgotPasswordActivity.class);
                intent.putExtra(ForgotPasswordActivity.EXTRA_EMAIL, edtEmail.getText().toString().trim());
                startActivity(intent);
            }
        });
    }

    // Khóa nút trong lúc chờ Firebase trả lời để tránh bấm hai lần
    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
    }

    // Kiểm tra dữ liệu nhập rồi gửi lên Firebase
    private void handleLogin() {
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email = edtEmail.getText().toString().trim();
        String password = edtPassword.getText().toString();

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
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_password_empty));
            edtPassword.requestFocus();
            return;
        }

        setLoading(true);
        // Firebase xử lý bất đồng bộ: kết quả trả về trong onComplete
        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        setLoading(false);
                        if (task.isSuccessful()) {
                            finishLogin(auth.getCurrentUser());
                        } else {
                            Log.w(TAG, "Đăng nhập thất bại", task.getException());
                            tilPassword.setError(AuthHelper.toMessage(LoginActivity.this, task.getException()));
                        }
                    }
                });
    }

    // Firebase đã xác thực: nối với hồ sơ cục bộ, lưu phiên rồi vào màn hình chính
    private void finishLogin(FirebaseUser firebaseUser) {
        boolean ok = AuthHelper.completeLogin(this, firebaseUser, cbRemember.isChecked());
        if (!ok) {
            auth.signOut();
            Toast.makeText(this, R.string.auth_error_profile, Toast.LENGTH_LONG).show();
            return;
        }
        startActivity(new Intent(LoginActivity.this, MainActivity.class));
        finish(); // đóng màn hình đăng nhập để Back không quay lại
    }
}