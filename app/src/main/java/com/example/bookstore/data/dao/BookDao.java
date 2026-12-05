package com.example.bookstore.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.bookstore.model.Book;

import java.util.List;

@Dao
public interface BookDao {

    @Insert
    long insert(Book book);

    @Query("SELECT * FROM books WHERE id = :id")
    Book getById(int id);

    // Một câu truy vấn cho mọi tổ hợp lọc: categoryId <= 0 là mọi thể loại, keyword rỗng là không tìm kiếm.
    // sort: 1 giá tăng, 2 giá giảm, 3 bán chạy, còn lại là mới nhất.
    @Query("SELECT * FROM books WHERE is_hidden = 0 "
            + "AND (:categoryId <= 0 OR categoryId = :categoryId) "
            + "AND (:keyword = '' OR searchText LIKE '%' || :keyword || '%') "
            + "ORDER BY CASE WHEN :sort = 1 THEN price END ASC, "
            + "CASE WHEN :sort = 2 THEN price END DESC, "
            + "CASE WHEN :sort = 3 THEN sold END DESC, id DESC")
    List<Book> search(int categoryId, String keyword, int sort);

    // Danh sách cho quản trị viên: gồm cả sách đang ẩn
    @Query("SELECT * FROM books WHERE (:keyword = '' OR searchText LIKE '%' || :keyword || '%') ORDER BY id DESC")
    List<Book> searchForAdmin(String keyword);

    // Sửa thông tin sách, không đụng tới số đã bán, điểm sao, ngày tạo
    @Query("UPDATE books SET title = :title, author = :author, publisher = :publisher, price = :price, "
            + "originalPrice = :originalPrice, stock = :stock, description = :description, image = :image, "
            + "categoryId = :categoryId, is_hidden = :hidden, searchText = :searchText WHERE id = :id")
    int updateEditable(int id, String title, String author, String publisher, long price, long originalPrice,
                       int stock, String description, String image, int categoryId, boolean hidden,
                       String searchText);

    @Query("SELECT stock FROM books WHERE id = :bookId")
    Integer getStock(int bookId);

    // Trừ tồn kho chỉ khi còn đủ hàng; trả về số dòng được cập nhật (0 nghĩa là không đủ hàng)
    @Query("UPDATE books SET stock = stock - :qty, sold = sold + :qty WHERE id = :bookId AND stock >= :qty")
    int decreaseStock(int bookId, int qty);

    // Trả lại tồn kho khi hủy đơn
    @Query("UPDATE books SET stock = stock + :qty, sold = MAX(sold - :qty, 0) WHERE id = :bookId")
    int restock(int bookId, int qty);

    // Số sao của sách = trung bình các đánh giá
    @Query("UPDATE books SET rating = (SELECT AVG(rating) FROM reviews WHERE bookId = :bookId) WHERE id = :bookId")
    int refreshRating(int bookId);

    @Query("SELECT b.* FROM books b INNER JOIN wishlist w ON w.bookId = b.id "
            + "WHERE w.userId = :userId AND b.is_hidden = 0 ORDER BY w.createdAt DESC, b.id DESC")
    List<Book> getWishlistBooks(int userId);

    @Query("SELECT COUNT(*) FROM books")
    int countAll();
}