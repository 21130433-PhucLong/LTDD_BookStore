package com.example.bookstore.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bookstore.R;
import com.example.bookstore.data.AppRepository;
import com.example.bookstore.model.User;
import com.example.bookstore.util.AuthHelper;
import com.example.bookstore.util.ValidationUtil;
import com.example.bookstore.util.WindowUtil;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout tilFullName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPhone;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirmPassword;
    private EditText edtFullName;
    private EditText edtEmail;
    private EditText edtPhone;
    private EditText edtPassword;
    private EditText edtConfirmPassword;
    private Button btnRegister;
    private TextView tvGoLogin;

    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        WindowUtil.applySystemBarsPadding(findViewById(R.id.main), true);

        auth = AuthHelper.auth();
        initViews();
        setEvents();
    }

    private void initViews() {
        tilFullName = findViewById(R.id.tilFullName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPhone = findViewById(R.id.tilPhone);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        edtFullName = findViewById(R.id.edtFullName);
        edtEmail = findViewById(R.id.edtEmail);
        edtPhone = findViewById(R.id.edtPhone);
        edtPassword = findViewById(R.id.edtPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvGoLogin = findViewById(R.id.tvGoLogin);
    }

    private void setEvents() {
        btnRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleRegister();
            }
        });

        // Màn hình đăng nhập đang nằm dưới trong back stack nên chỉ cần đóng màn hình này
        tvGoLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    // Xóa toàn bộ thông báo lỗi cũ
    private void clearErrors() {
        tilFullName.setError(null);
        tilEmail.setError(null);
        tilPhone.setError(null);
        tilPassword.setError(null);
        tilConfirmPassword.setError(null);
    }

    // Kiểm tra từng trường theo thứ tự, gặp lỗi đầu tiên thì dừng; hợp lệ thì tạo tài khoản Firebase
    private void handleRegister() {
        clearErrors();

        final String fullName = edtFullName.getText().toString().trim();
        final String email = edtEmail.getText().toString().trim();
        final String phone = edtPhone.getText().toString().trim();
        String password = edtPassword.getText().toString();
        String confirm = edtConfirmPassword.getText().toString();

        if (fullName.isEmpty()) {
            tilFullName.setError(getString(R.string.error_name_empty));
            edtFullName.requestFocus();
            return;
        }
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
        if (!ValidationUtil.isValidPhone(phone)) {
            tilPhone.setError(getString(R.string.error_phone_invalid));
            edtPhone.requestFocus();
            return;
        }
        if (!ValidationUtil.isValidPassword(password)) {
            tilPassword.setError(getString(R.string.error_password_short));
            edtPassword.requestFocus();
            return;
        }
        if (confirm.isEmpty()) {
            tilConfirmPassword.setError(getString(R.string.error_confirm_empty));
            edtConfirmPassword.requestFocus();
            return;
        }
        if (!confirm.equals(password)) {
            tilConfirmPassword.setError(getString(R.string.error_confirm_not_match));
            edtConfirmPassword.requestFocus();
            return;
        }

        btnRegister.setEnabled(false); // tránh bấm hai lần
        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            onRegistered(fullName, email, phone);
                        } else {
                            btnRegister.setEnabled(true);
                            showError(task.getException());
                        }
                    }
                });
    }

    // Tài khoản Firebase đã được tạo: lưu tên vào Firebase, tạo hồ sơ cục bộ rồi về màn hình đăng nhập
    private void onRegistered(String fullName, String email, String phone) {
        FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser != null) {
            firebaseUser.updateProfile(new UserProfileChangeRequest.Builder()
                    .setDisplayName(fullName).build());
        }

        AppRepository repo = AppRepository.getInstance(this);
        User local = repo.ensureLocalUser(email, fullName);
        if (local != null) {
            String address = local.getAddress() == null ? "" : local.getAddress();
            repo.updateProfile(local.getId(), fullName, phone, address);
        }

        // Gửi email xác minh (không chờ kết quả, người dùng có thể gửi lại trong tab Tài khoản)
        if (firebaseUser != null) {
            firebaseUser.sendEmailVerification();
        }

        auth.signOut(); // đăng ký xong quay về Login để đăng nhập
        Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
        intent.putExtra("email", email);
        // CLEAR_TOP: xóa các màn hình nằm trên Login cũ, tránh có hai Login trong back stack
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        finish();
    }

    private void showError(Exception e) {
        if (e instanceof FirebaseAuthUserCollisionException) {
            tilEmail.setError(getString(R.string.error_email_exists));
            edtEmail.requestFocus();
        } else {
            Toast.makeText(this, AuthHelper.toMessage(this, e), Toast.LENGTH_LONG).show();
        }
    }
}