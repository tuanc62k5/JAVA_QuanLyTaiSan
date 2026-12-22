package model;

import java.time.LocalDate;

public record DashboardFilter(String period, LocalDate from, LocalDate to, Integer departmentId) {}
