package com.example.bookstore.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.bookstore.model.Review;

import java.util.List;

@Dao
public interface ReviewDao {

    @Insert
    long insert(Review review);

    @Query("UPDATE reviews SET rating = :rating, comment = :comment WHERE userId = :userId AND bookId = :bookId")
    int update(int userId, int bookId, int rating, String comment);

    @Query("SELECT * FROM reviews WHERE bookId = :bookId ORDER BY createdAt DESC, id DESC")
    List<Review> getByBook(int bookId);

    @Query("SELECT * FROM reviews WHERE userId = :userId AND bookId = :bookId LIMIT 1")
    Review find(int userId, int bookId);

    // Số lần người dùng đã nhận cuốn sách này (đơn có trạng thái status, thường là "đã giao")
    @Query("SELECT COUNT(*) FROM order_items oi INNER JOIN orders o ON o.id = oi.orderId "
            + "WHERE o.userId = :userId AND oi.bookId = :bookId AND o.status = :status")
    int countPurchases(int userId, int bookId, String status);
}