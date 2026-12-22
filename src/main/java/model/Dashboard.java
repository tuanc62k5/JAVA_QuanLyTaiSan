package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record Dashboard(long total, BigDecimal value, List<Metric> metrics, List<Group> technical,
                        long technicalTotal, List<Group> categories, List<Group> departments,
                        List<Point> trend, List<Activity> recent, List<Metric> tasks) {
    public record Metric(String key, String label, String icon, long count) {}
    public record Group(String label, long count, BigDecimal value, double percent, Integer id) {}
    public record Point(String label, long imports, long allocations) {}
    public record Department(int id, String name) {}
    public record Activity(int assetId, String code, String asset, String kind, String department,
                           LocalDate date, String detail) {}
    public record Asset(int id, String code, String name, String department, String state, BigDecimal value) {}
    public record Inventory(int id, String code, String name, String department, String state, LocalDate date) {}
}
