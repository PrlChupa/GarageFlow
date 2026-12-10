package com.garageflow.repository;

import com.garageflow.model.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Read-only aggregate queries, calculated by the database so that large tables are not loaded. */
public interface StatisticsRepository {
    record ServiceStat(String name, long timesPerformed, BigDecimal revenue) {
    }

    record MechanicLoad(String name, long activeOrders, long completedOrders, BigDecimal completedRevenue) {
    }

    record CustomerStat(String name, long vehicles, long orders, BigDecimal billed, BigDecimal paid) {
    }

    BigDecimal totalRevenue();

    /** @return payments received per day in the range, days without payments are absent */
    Map<LocalDate, BigDecimal> revenueByDay(LocalDate from, LocalDate to);

    /** @return number of orders per status for orders created in the range */
    Map<OrderStatus, Long> ordersByStatus(LocalDate from, LocalDate to);

    /** @return services on non-cancelled orders created in the range, most frequent first */
    List<ServiceStat> servicesPerformed(LocalDate from, LocalDate to);

    List<MechanicLoad> mechanicWorkload();

    List<CustomerStat> customerStatistics();
}
