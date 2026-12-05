package com.example.bookstore.data.dao;

import androidx.room.Dao;
import androidx.room.Query;

import com.example.bookstore.model.Voucher;

import java.util.List;

@Dao
public interface VoucherDao {

    @Query("SELECT * FROM vouchers WHERE code = :code LIMIT 1")
    Voucher findByCode(String code);

    // Các mã đang bật và chưa hết hạn (expiredAt dạng yyyy-MM-dd so sánh chuỗi được)
    @Query("SELECT * FROM vouchers WHERE is_active = 1 AND expiredAt >= :today ORDER BY minOrder")
    List<Voucher> getActive(String today);
}