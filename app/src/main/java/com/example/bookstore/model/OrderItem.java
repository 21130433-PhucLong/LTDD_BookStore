package com.example.bookstore.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Một dòng trong đơn hàng. unitPrice là giá tại thời điểm mua,
 * nên giá sách đổi sau này không làm sai đơn cũ. Xóa đơn thì xóa luôn các dòng chi tiết.
 */
@Entity(tableName = "order_items",
        foreignKeys = {
                @ForeignKey(entity = Order.class, parentColumns = "id", childColumns = "orderId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Book.class, parentColumns = "id", childColumns = "bookId")},
        indices = {@Index("orderId"), @Index("bookId")})
public class OrderItem {

    @PrimaryKey(autoGenerate = true)
    private int id;
    private int orderId;
    private int bookId;
    private int quantity;
    private long unitPrice;
    @Ignore
    private String bookTitle; // lấy kèm khi đọc, không phải cột của bảng
    @Ignore
    private String bookImage;

    public OrderItem() {
    }

    public long getSubtotal() {
        return unitPrice * quantity;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public long getUnitPrice() { return unitPrice; }
    public void setUnitPrice(long unitPrice) { this.unitPrice = unitPrice; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public String getBookImage() { return bookImage; }
    public void setBookImage(String bookImage) { this.bookImage = bookImage; }
}