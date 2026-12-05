package com.example.bookstore.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.bookstore.model.Wishlist;

import java.util.List;

@Dao
public interface WishlistDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(Wishlist item);

    @Query("SELECT COUNT(*) FROM wishlist WHERE userId = :userId AND bookId = :bookId")
    int count(int userId, int bookId);

    @Query("DELETE FROM wishlist WHERE userId = :userId AND bookId = :bookId")
    int delete(int userId, int bookId);

    @Query("SELECT bookId FROM wishlist WHERE userId = :userId")
    List<Integer> getBookIds(int userId);
}