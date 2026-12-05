package com.example.bookstore.data;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.util.Log;

import com.example.bookstore.data.dao.BookDao;
import com.example.bookstore.data.dao.CartDao;
import com.example.bookstore.data.dao.CategoryCount;
import com.example.bookstore.data.dao.CategoryDao;
import com.example.bookstore.data.dao.OrderDao;
import com.example.bookstore.data.dao.ReviewDao;
import com.example.bookstore.data.dao.StatRow;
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
import com.example.bookstore.util.VoucherUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Callable;

public class AppRepository {

    // Cách sắp xếp sách (thứ tự khớp với mảng sort_options trong strings.xml)
    public static final int SORT_NEWEST = 0;
    public static final int SORT_PRICE_ASC = 1;
    public static final int SORT_PRICE_DESC = 2;
    public static final int SORT_BEST_SELLER = 3;

    // Kết quả của addToCart
    public static final int ADD_SUCCESS = 0;
    public static final int ADD_EXCEEDS_STOCK = 1;
    public static final int ADD_ERROR = 2;

    // Kết quả của placeOrder: số dương là id đơn mới, số âm là lỗi
    public static final long ORDER_ERR_EMPTY_CART = -1;
    public static final long ORDER_ERR_STOCK = -2;
    public static final long ORDER_ERR_OTHER = -3;
    public static final long ORDER_ERR_VOUCHER = -4;

    // Kết quả của changePassword
    public static final int PW_OK = 0;
    public static final int PW_WRONG_OLD = 1;
    public static final int PW_ERROR = 2;

    // Kết quả của changeOrderStatus
    public static final int CHANGE_OK = 0;
    public static final int CHANGE_INVALID = 1;
    public static final int CHANGE_ERROR = 2;

    private static AppRepository instance;

    private final AppDatabase db;
    private final UserDao userDao;
    private final CategoryDao categoryDao;
    private final BookDao bookDao;
    private final CartDao cartDao;
    private final OrderDao orderDao;
    private final WishlistDao wishlistDao;
    private final ReviewDao reviewDao;
    private final VoucherDao voucherDao;

    public static synchronized AppRepository getInstance(Context context) {
        if (instance == null) {
            instance = new AppRepository(context.getApplicationContext());
        }
        return instance;
    }

    private AppRepository(Context context) {
        db = AppDatabase.getInstance(context);
        userDao = db.userDao();
        categoryDao = db.categoryDao();
        bookDao = db.bookDao();
        cartDao = db.cartDao();
        orderDao = db.orderDao();
        wishlistDao = db.wishlistDao();
        reviewDao = db.reviewDao();
        voucherDao = db.voucherDao();
    }

    // Ngoại lệ dùng để hủy transaction khi đặt hàng không thành công
    private static class OrderException extends RuntimeException {
        final long code;

        OrderException(long code) {
            super("Đặt hàng thất bại, mã lỗi " + code);
            this.code = code;
        }
    }

    // ---------------- Tiện ích ----------------

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    // Email được lưu và so sánh dạng chữ thường
    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    // ---------------- Người dùng ----------------

    public boolean isEmailExists(String email) {
        return userDao.countByEmail(normalizeEmail(email)) > 0;
    }

    // Thêm khách hàng mới; trả về id, hoặc -1 nếu lỗi (ví dụ trùng email)
    public long insertUser(String name, String email, String phone, String password) {
        String salt = PasswordUtil.generateSalt();
        User user = new User();
        user.setName(name.trim());
        user.setEmail(normalizeEmail(email));
        user.setPhone(phone);
        user.setAddress("");
        user.setRole(User.ROLE_CUSTOMER);
        user.setSalt(salt);
        user.setPasswordHash(PasswordUtil.hash(password, salt));
        user.setCreatedAt(now());
        try {
            return userDao.insert(user);
        } catch (SQLiteConstraintException e) {
            return -1;
        }
    }

    // Kiểm tra đăng nhập; đúng thì trả về User, sai thì trả về null
    public User checkLogin(String email, String password) {
        User user = userDao.findByEmail(normalizeEmail(email));
        if (user != null && PasswordUtil.hash(password, user.getSalt()).equals(user.getPasswordHash())) {
            return user;
        }
        return null;
    }

    public User getUserById(int id) {
        return userDao.findById(id);
    }

    public boolean updateProfile(int userId, String name, String phone, String address) {
        return userDao.updateProfile(userId, name.trim(), phone.trim(), address.trim()) > 0;
    }

    // Đổi mật khẩu: kiểm tra mật khẩu cũ, rồi lưu salt mới và hash mới
    public int changePassword(int userId, String oldPassword, String newPassword) {
        User user = userDao.findById(userId);
        if (user == null) {
            return PW_ERROR;
        }
        if (!PasswordUtil.hash(oldPassword, user.getSalt()).equals(user.getPasswordHash())) {
            return PW_WRONG_OLD;
        }
        String newSalt = PasswordUtil.generateSalt();
        int rows = userDao.updatePassword(userId, newSalt, PasswordUtil.hash(newPassword, newSalt));
        return rows > 0 ? PW_OK : PW_ERROR;
    }

    // Hồ sơ cục bộ ứng với một tài khoản Firebase: tìm theo email, chưa có thì tạo mới.
    // Email admin được gán vai trò admin, còn lại là khách hàng.
    public User ensureLocalUser(String email, String displayName) {
        String normalized = normalizeEmail(email);
        User user = userDao.findByEmail(normalized);
        if (user != null) {
            return user;
        }
        User created = new User();
        String name = (displayName == null || displayName.trim().isEmpty()) ? normalized : displayName.trim();
        created.setName(name);
        created.setEmail(normalized);
        created.setPhone("");
        created.setAddress("");
        created.setRole(AppDatabase.ADMIN_EMAIL.equals(normalized) ? User.ROLE_ADMIN : User.ROLE_CUSTOMER);
        created.setCreatedAt(now());
        try {
            created.setId((int) userDao.insert(created));
            return created;
        } catch (SQLiteConstraintException e) {
            return userDao.findByEmail(normalized);
        }
    }


    // ---------------- Thể loại ----------------

    public List<Category> getAllCategories() {
        return categoryDao.getAll();
    }

    // Thể loại kèm số sách đang hiển thị
    public List<Category> getCategoriesWithCount() {
        List<Category> list = new ArrayList<>();
        for (CategoryCount row : categoryDao.getAllWithCount()) {
            Category category = new Category();
            category.setId(row.id);
            category.setName(row.name);
            category.setBookCount(row.bookCount);
            list.add(category);
        }
        return list;
    }

    // ---------------- Sách ----------------

    // Danh sách sách cho khách: categoryId <= 0 là mọi thể loại; keyword rỗng là không tìm kiếm
    public List<Book> getBooks(int categoryId, String keyword, int sortMode) {
        String normalized = TextUtil.toSearchText(keyword == null ? "" : keyword);
        return bookDao.search(categoryId, normalized, sortMode);
    }

    // Danh sách cho quản trị viên: gồm cả sách đang ẩn
    public List<Book> getAllBooksForAdmin(String keyword) {
        return bookDao.searchForAdmin(TextUtil.toSearchText(keyword == null ? "" : keyword));
    }

    public Book getBookById(int bookId) {
        return bookDao.getById(bookId);
    }

    // Thêm sách mới; trả về id (> 0) hoặc -1 nếu lỗi
    public long insertBook(Book book) {
        book.setId(0); // id = 0 để Room tự tăng
        book.setSearchText(TextUtil.toSearchText(book.getTitle() + " " + book.getAuthor()));
        book.setCreatedAt(now());
        try {
            return bookDao.insert(book);
        } catch (SQLiteConstraintException e) {
            return -1;
        }
    }

    public boolean updateBook(Book book) {
        String searchText = TextUtil.toSearchText(book.getTitle() + " " + book.getAuthor());
        int rows = bookDao.updateEditable(book.getId(), book.getTitle(), book.getAuthor(), book.getPublisher(),
                book.getPrice(), book.getOriginalPrice(), book.getStock(), book.getDescription(),
                book.getImage(), book.getCategoryId(), book.isHidden(), searchText);
        return rows > 0;
    }

    // ---------------- Giỏ hàng ----------------

    // Thêm sách vào giỏ: đã có thì cộng dồn số lượng, nhưng tổng không được vượt tồn kho
    public int addToCart(final int userId, final int bookId, final int quantity) {
        try {
            return db.runInTransaction(new Callable<Integer>() {
                @Override
                public Integer call() {
                    Integer stock = bookDao.getStock(bookId);
                    if (stock == null) {
                        return ADD_ERROR;
                    }
                    CartItem existing = cartDao.find(userId, bookId);
                    int newQty = (existing == null ? 0 : existing.getQuantity()) + quantity;
                    if (newQty > stock) {
                        return ADD_EXCEEDS_STOCK;
                    }
                    if (existing == null) {
                        CartItem item = new CartItem();
                        item.setUserId(userId);
                        item.setBookId(bookId);
                        item.setQuantity(newQty);
                        cartDao.insert(item);
                    } else {
                        cartDao.updateQuantity(existing.getId(), newQty);
                    }
                    return ADD_SUCCESS;
                }
            });
        } catch (Exception e) {
            Log.e("AppRepository", "Lỗi khi thêm vào giỏ", e);
            return ADD_ERROR;
        }
    }

    // Đọc giỏ hàng của một người dùng kèm thông tin sách
    public List<CartItem> getCartItems(int userId) {
        List<CartItem> items = cartDao.getByUser(userId);
        for (CartItem item : items) {
            item.setBook(bookDao.getById(item.getBookId()));
        }
        return items;
    }

    public boolean updateCartQuantity(int cartId, int quantity) {
        return cartDao.updateQuantity(cartId, quantity) > 0;
    }

    public void deleteCartItem(int cartId) {
        cartDao.delete(cartId);
    }

    public void clearCart(int userId) {
        cartDao.clear(userId);
    }

    // Số dòng trong giỏ, dùng cho số nhỏ trên biểu tượng tab Giỏ hàng
    public int getCartCount(int userId) {
        return cartDao.count(userId);
    }

    // ---------------- Đặt hàng ----------------

    // Đặt hàng: tạo đơn, tạo các dòng chi tiết, trừ tồn kho, xóa giỏ.
    // Tất cả nằm trong MỘT transaction: có lỗi (ném ngoại lệ) thì Room hủy toàn bộ thay đổi.
    // Trả về id đơn (> 0) hoặc mã lỗi (ORDER_ERR_*)
    public long placeOrder(final int userId, final String receiverName, final String phone,
                           final String address, final String paymentMethod, final String note,
                           final String voucherCode) {
        try {
            return db.runInTransaction(new Callable<Long>() {
                @Override
                public Long call() {
                    List<CartItem> items = getCartItems(userId);
                    if (items.isEmpty()) {
                        throw new OrderException(ORDER_ERR_EMPTY_CART);
                    }

                    long subtotal = 0;
                    for (CartItem item : items) {
                        subtotal += item.getSubtotal();
                    }
                    long shippingFee = Order.calculateShippingFee(subtotal);

                    // Kiểm tra lại mã giảm giá tại đây, không tin dữ liệu từ giao diện
                    long discount = 0;
                    String savedCode = null;
                    if (voucherCode != null && !voucherCode.trim().isEmpty()) {
                        Voucher voucher = getVoucherByCode(voucherCode);
                        if (VoucherUtil.check(voucher, subtotal) != VoucherUtil.OK) {
                            throw new OrderException(ORDER_ERR_VOUCHER);
                        }
                        discount = voucher.calculateDiscount(subtotal);
                        savedCode = voucher.getCode();
                    }

                    Order order = new Order();
                    order.setUserId(userId);
                    order.setTotal(subtotal + shippingFee - discount);
                    order.setShippingFee(shippingFee);
                    order.setStatus(Order.STATUS_PENDING);
                    order.setReceiverName(receiverName);
                    order.setPhone(phone);
                    order.setAddress(address);
                    order.setPaymentMethod(paymentMethod);
                    order.setNote(note);
                    order.setVoucherCode(savedCode);
                    order.setDiscountAmount(discount);
                    order.setCreatedAt(now());
                    long orderId = orderDao.insert(order);

                    for (CartItem item : items) {
                        int qty = item.getQuantity();
                        // Trừ tồn kho chỉ khi còn đủ hàng; không đủ thì hủy cả đơn
                        if (bookDao.decreaseStock(item.getBookId(), qty) != 1) {
                            throw new OrderException(ORDER_ERR_STOCK);
                        }
                        OrderItem line = new OrderItem();
                        line.setOrderId((int) orderId);
                        line.setBookId(item.getBookId());
                        line.setQuantity(qty);
                        line.setUnitPrice(item.getBook().getPrice());
                        orderDao.insertItem(line);
                    }

                    cartDao.clear(userId);
                    return orderId;
                }
            });
        } catch (OrderException e) {
            return e.code;
        } catch (Exception e) {
            Log.e("AppRepository", "Lỗi khi đặt hàng", e);
            return ORDER_ERR_OTHER;
        }
    }

    // Điền các trường tính thêm (số sản phẩm, tên khách) cho một đơn
    private Order fillOrder(Order order) {
        if (order != null) {
            order.setItemCount(orderDao.sumQuantity(order.getId()));
            order.setCustomerName(userDao.getName(order.getUserId()));
        }
        return order;
    }

    private List<Order> fillOrders(List<Order> orders) {
        for (Order order : orders) {
            fillOrder(order);
        }
        return orders;
    }

    public Order getOrderById(int orderId) {
        return fillOrder(orderDao.getById(orderId));
    }

    // Đơn của một người dùng. status rỗng: mọi trạng thái; newestFirst: mới nhất trước
    public List<Order> getOrdersByUser(int userId, String status, boolean newestFirst) {
        return fillOrders(orderDao.getByUser(userId, status == null ? "" : status, newestFirst ? 1 : 0));
    }

    // Đơn của mọi khách kèm tên khách (dành cho quản trị viên)
    public List<Order> getAllOrders(String status, boolean newestFirst) {
        return fillOrders(orderDao.getAll(status == null ? "" : status, newestFirst ? 1 : 0));
    }

    // Các dòng chi tiết của một đơn, kèm tên và ảnh sách
    public List<OrderItem> getOrderItems(int orderId) {
        List<OrderItem> items = orderDao.getItems(orderId);
        for (OrderItem item : items) {
            Book book = bookDao.getById(item.getBookId());
            if (book != null) {
                item.setBookTitle(book.getTitle());
                item.setBookImage(book.getImage());
            }
        }
        return items;
    }

    // Trả lại tồn kho và giảm lượt bán cho mọi sách trong đơn (dùng khi hủy đơn)
    private void restockOrder(int orderId) {
        for (OrderItem item : orderDao.getItems(orderId)) {
            bookDao.restock(item.getBookId(), item.getQuantity());
        }
    }

    // Khách tự hủy đơn: chỉ được khi đơn của mình và còn chờ xác nhận. Hủy xong trả lại tồn kho.
    public boolean cancelOrder(final int orderId, final int userId, final String reason) {
        try {
            return db.runInTransaction(new Callable<Boolean>() {
                @Override
                public Boolean call() {
                    int rows = orderDao.updateStatusForUser(orderId, userId, Order.STATUS_PENDING,
                            Order.STATUS_CANCELLED, reason);
                    if (rows != 1) {
                        return false;
                    }
                    restockOrder(orderId);
                    return true;
                }
            });
        } catch (Exception e) {
            Log.e("AppRepository", "Lỗi khi hủy đơn", e);
            return false;
        }
    }

    // Quản trị viên đổi trạng thái đơn theo đúng quy tắc (Order.canTransition); hủy thì trả lại tồn kho
    public int changeOrderStatus(final int orderId, final String newStatus, final String reason) {
        try {
            return db.runInTransaction(new Callable<Integer>() {
                @Override
                public Integer call() {
                    Order order = orderDao.getById(orderId);
                    if (order == null) {
                        return CHANGE_ERROR;
                    }
                    if (!Order.canTransition(order.getStatus(), newStatus)) {
                        return CHANGE_INVALID;
                    }
                    // Điều kiện trạng thái cũ nằm trong câu UPDATE: đơn vừa bị đổi ở nơi khác thì rows = 0
                    int rows = orderDao.updateStatus(orderId, order.getStatus(), newStatus, reason);
                    if (rows != 1) {
                        return CHANGE_INVALID;
                    }
                    if (Order.STATUS_CANCELLED.equals(newStatus)) {
                        restockOrder(orderId);
                    }
                    return CHANGE_OK;
                }
            });
        } catch (Exception e) {
            Log.e("AppRepository", "Lỗi khi đổi trạng thái đơn", e);
            return CHANGE_ERROR;
        }
    }

    public int countOrdersByStatus(String status) {
        return orderDao.countByStatus(status);
    }

    // ---------------- Yêu thích ----------------

    public boolean isInWishlist(int userId, int bookId) {
        return wishlistDao.count(userId, bookId) > 0;
    }

    // Đang yêu thích thì bỏ, chưa thì thêm; trả về trạng thái mới (true = đang yêu thích)
    public boolean toggleWishlist(int userId, int bookId) {
        if (isInWishlist(userId, bookId)) {
            wishlistDao.delete(userId, bookId);
            return false;
        }
        Wishlist item = new Wishlist();
        item.setUserId(userId);
        item.setBookId(bookId);
        item.setCreatedAt(now());
        wishlistDao.insert(item);
        return true;
    }

    public Set<Integer> getWishlistBookIds(int userId) {
        return new HashSet<>(wishlistDao.getBookIds(userId));
    }

    public List<Book> getWishlistBooks(int userId) {
        return bookDao.getWishlistBooks(userId);
    }

    // ---------------- Đánh giá ----------------

    // Chỉ người có đơn "Đã giao" chứa cuốn sách này mới được đánh giá
    public boolean canReview(int userId, int bookId) {
        return reviewDao.countPurchases(userId, bookId, Order.STATUS_DELIVERED) > 0;
    }

    public List<Review> getReviewsByBook(int bookId) {
        List<Review> reviews = reviewDao.getByBook(bookId);
        for (Review review : reviews) {
            review.setUserName(userDao.getName(review.getUserId()));
        }
        return reviews;
    }

    public Review getUserReview(int userId, int bookId) {
        Review review = reviewDao.find(userId, bookId);
        if (review != null) {
            review.setUserName(userDao.getName(userId));
        }
        return review;
    }

    // Lưu đánh giá (chưa có thì thêm, có rồi thì sửa) rồi tính lại số sao trung bình của sách
    public boolean saveReview(final int userId, final int bookId, final int rating, final String comment) {
        if (!canReview(userId, bookId)) {
            return false;
        }
        try {
            db.runInTransaction(new Runnable() {
                @Override
                public void run() {
                    int rows = reviewDao.update(userId, bookId, rating, comment);
                    if (rows == 0) {
                        Review review = new Review();
                        review.setUserId(userId);
                        review.setBookId(bookId);
                        review.setRating(rating);
                        review.setComment(comment);
                        review.setCreatedAt(now());
                        reviewDao.insert(review);
                    }
                    bookDao.refreshRating(bookId);
                }
            });
            return true;
        } catch (Exception e) {
            Log.e("AppRepository", "Lỗi khi lưu đánh giá", e);
            return false;
        }
    }

    // ---------------- Mã giảm giá ----------------

    // Tìm mã theo nội dung người dùng nhập (không phân biệt hoa thường), không có thì trả về null
    public Voucher getVoucherByCode(String code) {
        if (code == null) {
            return null;
        }
        return voucherDao.findByCode(code.trim().toUpperCase(Locale.ROOT));
    }

    public List<Voucher> getActiveVouchers() {
        return voucherDao.getActive(today());
    }

    // ---------------- Thống kê (quản trị viên) ----------------

    public long getDeliveredRevenue() {
        return orderDao.sumTotalByStatus(Order.STATUS_DELIVERED);
    }

    public List<StatRow> getOrderCountsByStatus() {
        return orderDao.countGroupedByStatus();
    }

    public List<StatRow> getTopBooks(int limit) {
        return orderDao.topBooks(Order.STATUS_DELIVERED, limit);
    }

    public List<StatRow> getRevenueByCategory() {
        return orderDao.revenueByCategory(Order.STATUS_DELIVERED);
    }

    public List<StatRow> getRevenueByDay(int limit) {
        return orderDao.revenueByDay(Order.STATUS_DELIVERED, limit);
    }

    public int countCustomers() {
        return userDao.countByRole(User.ROLE_CUSTOMER);
    }

    public int countBooks() {
        return bookDao.countAll();
    }
}