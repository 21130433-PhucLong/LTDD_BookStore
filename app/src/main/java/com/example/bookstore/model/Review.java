package com.example.bookstore.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Một đánh giá của khách hàng về một cuốn sách (1 đến 5 sao kèm nhận xét).
 * Mỗi người đánh giá một sách tối đa một lần. userName lấy kèm khi đọc, không phải cột của bảng.
 */
@Entity(tableName = "reviews",
        foreignKeys = {
                @ForeignKey(entity = Book.class, parentColumns = "id", childColumns = "bookId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = User.class, parentColumns = "id", childColumns = "userId",
                        onDelete = ForeignKey.CASCADE)},
        indices = {@Index(value = {"bookId", "userId"}, unique = true), @Index("userId")})
public class Review {

    @PrimaryKey(autoGenerate = true)
    private int id;
    private int bookId;
    private int userId;
    private int rating;
    private String comment;
    private String createdAt;
    @Ignore
    private String userName;

    public Review() {
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
}