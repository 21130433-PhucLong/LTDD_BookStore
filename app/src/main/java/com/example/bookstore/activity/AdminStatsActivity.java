package com.example.bookstore.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bookstore.R;
import com.example.bookstore.data.AppRepository;
import com.example.bookstore.data.dao.StatRow;
import com.example.bookstore.util.AdminUtil;
import com.example.bookstore.util.FormatUtil;
import com.example.bookstore.util.StatusUtil;
import com.example.bookstore.util.UiUtil;
import com.example.bookstore.util.WindowUtil;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Thống kê cho quản trị viên: doanh thu, đơn theo trạng thái, sách bán chạy, doanh thu theo thể loại và theo ngày.
 * Các truy vấn tổng hợp chạy trên luồng nền (ExecutorService) rồi mới cập nhật giao diện,
 * để màn hình không bị đứng khi dữ liệu lớn.
 */
public class AdminStatsActivity extends AppCompatActivity {

    // Gói kết quả truy vấn để chuyển từ luồng nền sang luồng giao diện
    private static class StatsData {
        long revenue;
        int customers;
        int books;
        List<StatRow> byStatus;
        List<StatRow> topBooks;
        List<StatRow> byCategory;
        List<StatRow> byDay;
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private View progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!AdminUtil.isCurrentUserAdmin(this)) {
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_stats);
        WindowUtil.applySystemBarsPadding(findViewById(R.id.main), false);
        WindowUtil.applyBottomInsetPadding(findViewById(R.id.contentLayout));
        UiUtil.setupBackToolbar(this, R.string.title_admin_stats);

        progress = findViewById(R.id.progress);
        loadStats();
    }

    // Đọc số liệu ở luồng nền, xong thì quay về luồng giao diện để hiển thị
    private void loadStats() {
        progress.setVisibility(View.VISIBLE);
        executor.execute(new Runnable() {
            @Override
            public void run() {
                AppRepository repo = AppRepository.getInstance(AdminStatsActivity.this);
                final StatsData data = new StatsData();
                data.revenue = repo.getDeliveredRevenue();
                data.customers = repo.countCustomers();
                data.books = repo.countBooks();
                data.byStatus = repo.getOrderCountsByStatus();
                data.topBooks = repo.getTopBooks(5);
                data.byCategory = repo.getRevenueByCategory();
                data.byDay = repo.getRevenueByDay(7);

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        // Người dùng có thể đã thoát màn hình trong lúc chờ
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        render(data);
                        progress.setVisibility(View.GONE);
                    }
                });
            }
        });
    }

    private void render(StatsData data) {
        LinearLayout llOverview = findViewById(R.id.llOverview);
        LinearLayout llStatus = findViewById(R.id.llStatus);
        LinearLayout llTopBooks = findViewById(R.id.llTopBooks);
        LinearLayout llCategory = findViewById(R.id.llCategory);
        LinearLayout llDay = findViewById(R.id.llDay);

        long totalOrders = 0;
        for (StatRow row : data.byStatus) {
            totalOrders += row.amount;
        }
        UiUtil.addLine(this, llOverview, getString(R.string.stats_revenue), FormatUtil.formatPrice(data.revenue), true);
        UiUtil.addLine(this, llOverview, getString(R.string.stats_total_orders), String.valueOf(totalOrders), false);
        UiUtil.addLine(this, llOverview, getString(R.string.stats_customers), String.valueOf(data.customers), false);
        UiUtil.addLine(this, llOverview, getString(R.string.stats_books), String.valueOf(data.books), false);

        // Đơn theo trạng thái: đổi mã (pending...) thành chữ tiếng Việt
        if (data.byStatus.isEmpty()) {
            addEmpty(llStatus);
        }
        for (StatRow row : data.byStatus) {
            UiUtil.addLine(this, llStatus, StatusUtil.getLabel(this, row.label), String.valueOf(row.amount), false);
        }

        if (data.topBooks.isEmpty()) {
            addEmpty(llTopBooks);
        }
        for (StatRow row : data.topBooks) {
            UiUtil.addLine(this, llTopBooks, row.label,
                    getString(R.string.stats_quantity_unit, (int) row.amount), false);
        }

        if (data.byCategory.isEmpty()) {
            addEmpty(llCategory);
        }
        for (StatRow row : data.byCategory) {
            UiUtil.addLine(this, llCategory, row.label, FormatUtil.formatPrice(row.amount), false);
        }

        if (data.byDay.isEmpty()) {
            addEmpty(llDay);
        }
        for (StatRow row : data.byDay) {
            UiUtil.addLine(this, llDay, row.label, FormatUtil.formatPrice(row.amount), false);
        }
    }

    private void addEmpty(LinearLayout parent) {
        UiUtil.addLine(this, parent, getString(R.string.stats_empty), "", false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown(); // giải phóng luồng nền khi đóng màn hình
    }
}