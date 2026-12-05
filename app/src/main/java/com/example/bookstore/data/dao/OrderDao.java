package com.example.bookstore.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.bookstore.model.Order;
import com.example.bookstore.model.OrderItem;

import java.util.List;

@Dao
public interface OrderDao {

    // Sắp xếp theo thời gian: newest = 1 mới nhất trước, newest = 0 cũ nhất trước
    String ORDER_BY_TIME = " ORDER BY CASE WHEN :newest = 1 THEN createdAt END DESC, "
            + "CASE WHEN :newest = 1 THEN id END DESC, "
            + "CASE WHEN :newest = 0 THEN createdAt END ASC, "
            + "CASE WHEN :newest = 0 THEN id END ASC";

    @Insert
    long insert(Order order);

    @Insert
    long insertItem(OrderItem item);

    @Query("SELECT * FROM orders WHERE id = :id")
    Order getById(int id);

    // status rỗng: mọi trạng thái
    @Query("SELECT * FROM orders WHERE userId = :userId AND (:status = '' OR status = :status)" + ORDER_BY_TIME)
    List<Order> getByUser(int userId, String status, int newest);

    @Query("SELECT * FROM orders WHERE (:status = '' OR status = :status)" + ORDER_BY_TIME)
    List<Order> getAll(String status, int newest);

    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id")
    List<OrderItem> getItems(int orderId);

    @Query("SELECT COALESCE(SUM(quantity), 0) FROM order_items WHERE orderId = :orderId")
    int sumQuantity(int orderId);

    // Đổi trạng thái chỉ khi đơn đang đúng trạng thái currentStatus; trả về 0 nếu đơn vừa bị đổi ở nơi khác
    @Query("UPDATE orders SET status = :newStatus, cancelReason = :reason "
            + "WHERE id = :orderId AND status = :currentStatus")
    int updateStatus(int orderId, String currentStatus, String newStatus, String reason);

    // Khách tự hủy: thêm điều kiện đúng chủ đơn
    @Query("UPDATE orders SET status = :newStatus, cancelReason = :reason "
            + "WHERE id = :orderId AND userId = :userId AND status = :currentStatus")
    int updateStatusForUser(int orderId, int userId, String currentStatus, String newStatus, String reason);

    @Query("SELECT COUNT(*) FROM orders WHERE status = :status")
    int countByStatus(String status);

    // ---------------- Thống kê ----------------

    @Query("SELECT COALESCE(SUM(total), 0) FROM orders WHERE status = :status")
    long sumTotalByStatus(String status);

    @Query("SELECT status AS label, COUNT(*) AS amount FROM orders GROUP BY status ORDER BY amount DESC")
    List<StatRow> countGroupedByStatus();

    @Query("SELECT b.title AS label, SUM(oi.quantity) AS amount FROM order_items oi "
            + "INNER JOIN orders o ON o.id = oi.orderId "
            + "INNER JOIN books b ON b.id = oi.bookId "
            + "WHERE o.status = :status GROUP BY b.id, b.title ORDER BY amount DESC LIMIT :limit")
    List<StatRow> topBooks(String status, int limit);

    @Query("SELECT c.name AS label, SUM(oi.quantity * oi.unitPrice) AS amount FROM order_items oi "
            + "INNER JOIN orders o ON o.id = oi.orderId "
            + "INNER JOIN books b ON b.id = oi.bookId "
            + "INNER JOIN categories c ON c.id = b.categoryId "
            + "WHERE o.status = :status GROUP BY c.id, c.name ORDER BY amount DESC")
    List<StatRow> revenueByCategory(String status);

    @Query("SELECT substr(createdAt, 1, 10) AS label, SUM(total) AS amount FROM orders WHERE status = :status "
            + "GROUP BY substr(createdAt, 1, 10) ORDER BY label DESC LIMIT :limit")
    List<StatRow> revenueByDay(String status, int limit);
}