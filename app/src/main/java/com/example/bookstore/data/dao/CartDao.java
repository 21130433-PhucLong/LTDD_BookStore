package com.example.bookstore.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.bookstore.model.CartItem;

import java.util.List;

@Dao
public interface CartDao {

    @Insert
    long insert(CartItem item);

    @Query("SELECT * FROM cart_items WHERE userId = :userId AND bookId = :bookId LIMIT 1")
    CartItem find(int userId, int bookId);

    // Giỏ của một người dùng, bỏ qua sách đã bị ẩn
    @Query("SELECT c.* FROM cart_items c INNER JOIN books b ON b.id = c.bookId "
            + "WHERE c.userId = :userId AND b.is_hidden = 0 ORDER BY c.id DESC")
    List<CartItem> getByUser(int userId);

    @Query("UPDATE cart_items SET quantity = :quantity WHERE id = :id")
    int updateQuantity(int id, int quantity);

    @Query("DELETE FROM cart_items WHERE id = :id")
    int delete(int id);

    @Query("DELETE FROM cart_items WHERE userId = :userId")
    int clear(int userId);

    @Query("SELECT COUNT(*) FROM cart_items c INNER JOIN books b ON b.id = c.bookId "
            + "WHERE c.userId = :userId AND b.is_hidden = 0")
    int count(int userId);
}