package com.example.bookstore.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

/**
 * Sách yêu thích: khóa chính ghép (userId, bookId) nên mỗi người chỉ yêu thích một cuốn một lần.
 */
@Entity(tableName = "wishlist",
        primaryKeys = {"userId", "bookId"},
        foreignKeys = {
                @ForeignKey(entity = User.class, parentColumns = "id", childColumns = "userId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Book.class, parentColumns = "id", childColumns = "bookId",
                        onDelete = ForeignKey.CASCADE)},
        indices = {@Index("bookId")})
public class Wishlist {

    private int userId;
    private int bookId;
    private String createdAt;

    public Wishlist() {
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}