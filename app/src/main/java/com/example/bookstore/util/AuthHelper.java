package com.example.bookstore.util;

import android.content.Context;

import com.example.bookstore.R;
import com.example.bookstore.data.AppRepository;
import com.example.bookstore.model.User;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserInfo;

public class AuthHelper {

    // FirebaseAuth dùng chung, email do Firebase gửi (đặt lại mật khẩu, xác minh) sẽ bằng tiếng Việt
    public static FirebaseAuth auth() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.setLanguageCode("vi");
        return auth;
    }

    // Sau khi Firebase xác thực thành công: tìm (hoặc tạo) hồ sơ cục bộ theo email rồi lưu phiên đăng nhập.
    // Trả về false nếu không lấy được hồ sơ.
    public static boolean completeLogin(Context context, FirebaseUser firebaseUser, boolean remember) {
        if (firebaseUser == null || firebaseUser.getEmail() == null) {
            return false;
        }
        User user = AppRepository.getInstance(context)
                .ensureLocalUser(firebaseUser.getEmail(), firebaseUser.getDisplayName());
        if (user == null) {
            return false;
        }
        new SessionManager(context).saveLogin(user.getId(), remember);
        return true;
    }

    // Tài khoản có đăng nhập bằng mật khẩu không (tài khoản chỉ dùng Google thì không có mật khẩu)
    public static boolean hasPasswordProvider(FirebaseUser user) {
        if (user == null) {
            return false;
        }
        for (UserInfo info : user.getProviderData()) {
            if ("password".equals(info.getProviderId())) {
                return true;
            }
        }
        return false;
    }

    // Đổi lỗi của Firebase thành thông báo tiếng Việt
    public static String toMessage(Context context, Exception e) {
        if (e instanceof FirebaseNetworkException) {
            return context.getString(R.string.auth_error_network);
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return context.getString(R.string.auth_error_too_many);
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return context.getString(R.string.error_email_exists);
        }
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return context.getString(R.string.error_password_short);
        }
        if (e instanceof FirebaseAuthException) {
            String code = ((FirebaseAuthException) e).getErrorCode();
            if ("ERROR_USER_DISABLED".equals(code)) {
                return context.getString(R.string.auth_error_disabled);
            }
            // Sai email, sai mật khẩu, không có tài khoản: gộp chung để không lộ email nào đã đăng ký
            return context.getString(R.string.error_login_failed);
        }
        return context.getString(R.string.auth_error_unknown);
    }

    // Được đặt hàng khi đã xác minh email; quản trị viên được miễn
    public static boolean isEmailVerifiedOrAdmin(Context context) {
        FirebaseUser user = auth().getCurrentUser();
        if (user == null) {
            return false;
        }
        return user.isEmailVerified() || AdminUtil.isCurrentUserAdmin(context);
    }

}