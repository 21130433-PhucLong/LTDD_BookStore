package com.example.bookstore.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.bookstore.model.User;

@Dao
public interface UserDao {

    @Insert
    long insert(User user);

    @Query("SELECT COUNT(*) FROM users WHERE email = :email")
    int countByEmail(String email);

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    User findByEmail(String email);

    @Query("SELECT * FROM users WHERE id = :id")
    User findById(int id);

    @Query("SELECT name FROM users WHERE id = :id")
    String getName(int id);

    @Query("UPDATE users SET name = :name, phone = :phone, address = :address WHERE id = :id")
    int updateProfile(int id, String name, String phone, String address);

    @Query("UPDATE users SET salt = :salt, passwordHash = :hash WHERE id = :id")
    int updatePassword(int id, String salt, String hash);

    @Query("SELECT COUNT(*) FROM users WHERE role = :role")
    int countByRole(String role);
}