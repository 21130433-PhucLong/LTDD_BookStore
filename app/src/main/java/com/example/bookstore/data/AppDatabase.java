package com.example.bookstore.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.bookstore.data.dao.BookDao;
import com.example.bookstore.data.dao.CartDao;
import com.example.bookstore.data.dao.CategoryDao;
import com.example.bookstore.data.dao.OrderDao;
import com.example.bookstore.data.dao.ReviewDao;
import com.example.bookstore.data.dao.UserDao;
import com.example.bookstore.data.dao.VoucherDao;
import com.example.bookstore.data.dao.WishlistDao;
import com.example.bookstore.model.Book;
import com.example.bookstore.model.CartItem;
import com.example.bookstore.model.Category;
import com.example.bookstore.model.Order;
import com.example.bookstore.model.OrderItem;
import com.example.bookstore.model.Review;
import com.example.bookstore.model.User;
import com.example.bookstore.model.Voucher;
import com.example.bookstore.model.Wishlist;
import com.example.bookstore.util.PasswordUtil;
import com.example.bookstore.util.TextUtil;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@Database(entities = {User.class, Category.class, Book.class, CartItem.class, Order.class,
        OrderItem.class, Wishlist.class, Review.class, Voucher.class},
        version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DB_NAME = "bookstore_room.db";
    public static final String ADMIN_EMAIL = "admin@bookstore.com";
    private static final String ADMIN_PASSWORD = "Admin123";

    private static volatile AppDatabase instance;

    public abstract UserDao userDao();

    public abstract CategoryDao categoryDao();

    public abstract BookDao bookDao();

    public abstract CartDao cartDao();

    public abstract OrderDao orderDao();

    public abstract WishlistDao wishlistDao();

    public abstract ReviewDao reviewDao();

    public abstract VoucherDao voucherDao();

    // Chỉ dùng một đối tượng database cho cả app
    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    Context appContext = context.getApplicationContext();
                    appContext.deleteDatabase("bookstore.db"); // xóa file SQLite cũ không còn dùng
                    instance = Room.databaseBuilder(appContext, AppDatabase.class, DB_NAME)
                            .allowMainThreadQueries() // như slide: dữ liệu nhỏ nên cho phép truy vấn trên luồng chính
                            .addCallback(new SeedCallback())
                            .build();
                }
            }
        }
        return instance;
    }

    // Chạy một lần khi file database được tạo
    private static class SeedCallback extends RoomDatabase.Callback {

        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);
            seedCategoriesAndBooks(db);
            seedAdmin(db);
            seedVouchers(db);
        }

        private String now() {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        }

        // Thứ tự quan trọng: thể loại trước, rồi mới tới sách (sách có khóa ngoại tới thể loại)
        private void seedCategoriesAndBooks(SupportSQLiteDatabase db) {
            String[] names = SeedData.CATEGORY_NAMES;
            for (int i = 0; i < names.length; i++) {
                ContentValues values = new ContentValues();
                values.put("id", i + 1);
                values.put("name", names[i]);
                db.insert("categories", SQLiteDatabase.CONFLICT_NONE, values);
            }
            for (Book book : SeedData.getBooks()) {
                ContentValues values = new ContentValues();
                values.put("title", book.getTitle());
                values.put("author", book.getAuthor());
                values.put("publisher", book.getPublisher());
                values.put("price", book.getPrice());
                values.put("originalPrice", book.getOriginalPrice());
                values.put("stock", book.getStock());
                values.put("sold", book.getSold());
                values.put("rating", book.getRating());
                values.put("description", book.getDescription());
                values.put("image", book.getImage());
                values.put("categoryId", book.getCategoryId());
                values.put("is_hidden", 0);
                values.put("searchText", TextUtil.toSearchText(book.getTitle() + " " + book.getAuthor()));
                values.put("createdAt", now());
                db.insert("books", SQLiteDatabase.CONFLICT_NONE, values);
            }
        }

        private void seedAdmin(SupportSQLiteDatabase db) {
            String salt = PasswordUtil.generateSalt();
            ContentValues values = new ContentValues();
            values.put("name", "Quản trị viên");
            values.put("email", ADMIN_EMAIL);
            values.put("phone", "0900000000");
            values.put("address", "");
            values.put("role", User.ROLE_ADMIN);
            values.put("salt", salt);
            values.put("passwordHash", PasswordUtil.hash(ADMIN_PASSWORD, salt));
            values.put("createdAt", now());
            db.insert("users", SQLiteDatabase.CONFLICT_NONE, values);
        }

        // TET2026 đã hết hạn để thử mã hết hạn
        private void seedVouchers(SupportSQLiteDatabase db) {
            insertVoucher(db, "WELCOME10", "Chào mừng khách mới", 10, 30000, 100000, "2027-12-31");
            insertVoucher(db, "SACH20", "Ưu đãi đơn lớn", 20, 80000, 250000, "2027-12-31");
            insertVoucher(db, "TET2026", "Mã đã hết hạn (dùng để thử)", 15, 50000, 100000, "2026-02-26");
        }

        private void insertVoucher(SupportSQLiteDatabase db, String code, String description,
                                   int percent, long maxDiscount, long minOrder, String expiredAt) {
            ContentValues values = new ContentValues();
            values.put("code", code);
            values.put("description", description);
            values.put("discountPercent", percent);
            values.put("maxDiscount", maxDiscount);
            values.put("minOrder", minOrder);
            values.put("is_active", 1);
            values.put("expiredAt", expiredAt);
            db.insert("vouchers", SQLiteDatabase.CONFLICT_NONE, values);
        }
    }
}