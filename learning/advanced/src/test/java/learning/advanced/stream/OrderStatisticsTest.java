package learning.advanced.stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("OrderStatistics：Stream 与命令式一致性")
class OrderStatisticsTest {

    private static List<Order> sampleOrders() {
        return List.of(
                new Order(1L, new BigDecimal("10.00"), OrderStatus.PAID, List.of(100L, 200L)),
                new Order(1L, new BigDecimal("5.50"), OrderStatus.PAID, List.of(100L)),
                new Order(2L, new BigDecimal("100.00"), OrderStatus.PAID, List.of(300L)),
                new Order(3L, new BigDecimal("20.00"), OrderStatus.PENDING, List.of(100L)),
                new Order(4L, new BigDecimal("7.00"), OrderStatus.CANCELLED, List.of(100L)),
                new Order(5L, new BigDecimal("15.00"), OrderStatus.PAID, List.of(100L, 100L)));
    }

    @Test
    void total_paid_by_user_stream_matches_imperative() {
        List<Order> orders = sampleOrders();
        assertEquals(
                OrderStatistics.totalPaidAmountByUserImperative(orders),
                OrderStatistics.totalPaidAmountByUserStream(orders));
    }

    @Test
    void top3_users_stream_matches_imperative() {
        List<Order> orders = sampleOrders();
        assertEquals(
                OrderStatistics.top3UserIdsByPaidSpendImperative(orders),
                OrderStatistics.top3UserIdsByPaidSpendStream(orders));
    }

    @Test
    void count_by_status_stream_matches_imperative() {
        List<Order> orders = sampleOrders();
        assertEquals(
                OrderStatistics.countByStatusImperative(orders),
                OrderStatistics.countByStatusStream(orders));
    }

    @Test
    void buyers_for_product_100_stream_matches_imperative() {
        List<Order> orders = sampleOrders();
        assertEquals(
                OrderStatistics.buyerUserIdsForProductImperative(orders, 100L),
                OrderStatistics.buyerUserIdsForProductStream(orders, 100L));
        assertEquals(List.of(1L, 3L, 4L, 5L), OrderStatistics.buyerUserIdsForProductStream(orders, 100L));
    }

    @Test
    void paid_product_ids_flat_stream_matches_imperative() {
        List<Order> orders = sampleOrders();
        assertEquals(
                OrderStatistics.paidOrderProductIdsFlatImperative(orders),
                OrderStatistics.paidOrderProductIdsFlatStream(orders));
        assertEquals(
                List.of(100L, 200L, 100L, 300L, 100L, 100L),
                OrderStatistics.paidOrderProductIdsFlatStream(orders));
    }
}
