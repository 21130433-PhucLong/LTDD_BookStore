package com.example.bookstore.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.bookstore.R;
import com.example.bookstore.activity.ChangePasswordActivity;
import com.example.bookstore.activity.EditProfileActivity;
import com.example.bookstore.activity.LoginActivity;
import com.example.bookstore.activity.OrderListActivity;
import com.example.bookstore.activity.WishlistActivity;
import com.example.bookstore.data.AppRepository;
import com.example.bookstore.model.User;
import com.example.bookstore.util.AuthHelper;
import com.example.bookstore.util.SessionManager;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseUser;

public class AccountFragment extends Fragment {

    private TextView tvName;
    private TextView tvEmail;
    private TextView tvPhone;
    private TextView tvAddress;
    private TextView tvVerifyStatus;
    private View llVerify;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_account, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvName = view.findViewById(R.id.tvName);
        tvEmail = view.findViewById(R.id.tvEmail);
        tvPhone = view.findViewById(R.id.tvPhone);
        tvAddress = view.findViewById(R.id.tvAddress);
        tvVerifyStatus = view.findViewById(R.id.tvVerifyStatus);
        llVerify = view.findViewById(R.id.llVerify);

        Button btnOrders = view.findViewById(R.id.btnOrders);
        Button btnWishlist = view.findViewById(R.id.btnWishlist);
        Button btnEditProfile = view.findViewById(R.id.btnEditProfile);
        Button btnChangePassword = view.findViewById(R.id.btnChangePassword);
        Button btnLogout = view.findViewById(R.id.btnLogout);
        Button btnResendVerify = view.findViewById(R.id.btnResendVerify);
        Button btnCheckVerified = view.findViewById(R.id.btnCheckVerified);

        btnOrders.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(requireContext(), OrderListActivity.class));
            }
        });
        btnWishlist.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(requireContext(), WishlistActivity.class));
            }
        });
        btnEditProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(requireContext(), EditProfileActivity.class));
            }
        });
        btnChangePassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(requireContext(), ChangePasswordActivity.class));
            }
        });
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Xóa phiên của app trước, rồi đăng xuất Firebase
                new SessionManager(requireContext()).logout();
                AuthHelper.auth().signOut();
                Intent intent = new Intent(requireActivity(), LoginActivity.class);
                // Xóa toàn bộ back stack, Login trở thành màn hình đầu tiên
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }
        });
        btnResendVerify.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resendVerification();
            }
        });
        btnCheckVerified.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                recheckVerification();
            }
        });
    }

    // Hiển thị lại thông tin mỗi lần quay về (ví dụ sau khi sửa hồ sơ)
    @Override
    public void onResume() {
        super.onResume();
        requireActivity().setTitle(R.string.tab_account);
        showUser();
        showVerifyState();
    }

    private void showUser() {
        int userId = new SessionManager(requireContext()).getUserId();
        User user = AppRepository.getInstance(requireContext()).getUserById(userId);
        if (user == null) {
            return;
        }
        tvName.setText(user.getName());
        tvEmail.setText(getString(R.string.label_email_value, user.getEmail()));
        tvPhone.setText(getString(R.string.label_phone_value, valueOrDefault(user.getPhone())));
        tvAddress.setText(getString(R.string.label_address_value, valueOrDefault(user.getAddress())));
    }

    // Trường chưa có dữ liệu thì hiện "Chưa cập nhật"
    private String valueOrDefault(String value) {
        return (value == null || value.isEmpty()) ? getString(R.string.not_updated) : value;
    }

    // ---------------- Xác minh email ----------------

    // Hiện trạng thái xác minh; chưa xác minh thì hiện hai nút gửi lại và kiểm tra lại
    private void showVerifyState() {
        FirebaseUser firebaseUser = AuthHelper.auth().getCurrentUser();
        if (firebaseUser == null) {
            tvVerifyStatus.setVisibility(View.GONE);
            llVerify.setVisibility(View.GONE);
            return;
        }
        boolean verified = firebaseUser.isEmailVerified();
        tvVerifyStatus.setVisibility(View.VISIBLE);
        tvVerifyStatus.setText(verified ? R.string.verify_status_ok : R.string.verify_status_no);
        tvVerifyStatus.setTextColor(requireContext().getColor(
                verified ? R.color.brand_green : R.color.error_red));
        llVerify.setVisibility(verified ? View.GONE : View.VISIBLE);
    }

    private void resendVerification() {
        FirebaseUser firebaseUser = AuthHelper.auth().getCurrentUser();
        if (firebaseUser == null) {
            return;
        }
        firebaseUser.sendEmailVerification().addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                if (!isAdded()) {
                    return; // Fragment đã rời màn hình trong lúc chờ
                }
                Toast.makeText(requireContext(),
                        task.isSuccessful() ? getString(R.string.msg_verify_sent)
                                : AuthHelper.toMessage(requireContext(), task.getException()),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // Tải lại thông tin tài khoản từ Firebase để biết người dùng đã bấm liên kết xác minh chưa
    private void recheckVerification() {
        FirebaseUser firebaseUser = AuthHelper.auth().getCurrentUser();
        if (firebaseUser == null) {
            return;
        }
        firebaseUser.reload().addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                if (!isAdded()) {
                    return;
                }
                showVerifyState();
                FirebaseUser current = AuthHelper.auth().getCurrentUser();
                boolean verified = current != null && current.isEmailVerified();
                Toast.makeText(requireContext(),
                        verified ? R.string.msg_verify_done : R.string.msg_verify_still_no,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}