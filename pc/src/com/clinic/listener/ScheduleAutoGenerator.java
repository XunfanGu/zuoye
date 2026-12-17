package com.clinic.listener;

import com.clinic.dao.ScheduleRuleDao;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 排班自动化：应用启动时执行一次全部启用规则，
 * 此后每天 00:05 自动补齐未来号源，规则结束日期前无需人工干预。
 */
@WebListener
public class ScheduleAutoGenerator implements ServletContextListener {

    private final ScheduleRuleDao scheduleRuleDao = new ScheduleRuleDao();
    private ScheduledExecutorService executor;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "schedule-auto-generator");
            thread.setDaemon(true);
            return thread;
        });
        // 启动后立即异步执行一次，避免阻塞应用启动
        executor.execute(this::runOnce);
        long initialDelay = Math.max(1, Duration.between(LocalDateTime.now(), nextRunTime()).getSeconds());
        executor.scheduleAtFixedRate(this::runOnce, initialDelay, 24 * 60 * 60, TimeUnit.SECONDS);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    /**
     * 下一次自动执行时间：每天 00:05。
     */
    private LocalDateTime nextRunTime() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayRun = now.toLocalDate().atTime(LocalTime.of(0, 5));
        return now.isBefore(todayRun) ? todayRun : todayRun.plusDays(1);
    }

    private void runOnce() {
        try {
            int generated = scheduleRuleDao.generateAll();
            System.out.println("[排班自动化] " + LocalDateTime.now().withNano(0)
                    + " 执行完成，新增排班 " + generated + " 条");
        } catch (Exception e) {
            System.err.println("[排班自动化] 执行失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
}
