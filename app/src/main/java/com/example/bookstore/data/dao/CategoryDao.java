package com.example.bookstore.data.dao;

import androidx.room.Dao;
import androidx.room.Query;

import com.example.bookstore.model.Category;

import java.util.List;

@Dao
public interface CategoryDao {

    @Query("SELECT * FROM categories ORDER BY id")
    List<Category> getAll();

    // LEFT JOIN để thể loại chưa có sách vẫn hiện (số lượng 0); chỉ đếm sách không bị ẩn
    @Query("SELECT c.id AS id, c.name AS name, COUNT(b.id) AS bookCount FROM categories c "
            + "LEFT JOIN books b ON b.categoryId = c.id AND b.is_hidden = 0 "
            + "GROUP BY c.id, c.name ORDER BY c.id")
    List<CategoryCount> getAllWithCount();
}