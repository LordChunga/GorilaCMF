package com.despensaisabel.pos.dao.sqlite;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class SqliteDateUtil {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private SqliteDateUtil() {
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt != null ? dt.format(DT_FMT) : LocalDateTime.now().format(DT_FMT);
    }

    public static String formatDate(LocalDate d) {
        return d != null ? d.format(DATE_FMT) : LocalDate.now().format(DATE_FMT);
    }

    public static LocalDateTime parseDateTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 19) {
            trimmed = trimmed.substring(0, 19);
        }
        trimmed = trimmed.replace('T', ' ');
        try {
            return LocalDateTime.parse(trimmed, DT_FMT);
        } catch (Exception ex) {
            return null;
        }
    }

    public static LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.length() >= 10) {
            trimmed = trimmed.substring(0, 10);
        }
        try {
            return LocalDate.parse(trimmed, DATE_FMT);
        } catch (Exception ex) {
            return null;
        }
    }

    public static BigDecimal getDecimal(ResultSet rs, String col) throws SQLException {
        String s = rs.getString(col);
        if (s == null || s.isBlank()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(s.trim()).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal getDecimalQty(ResultSet rs, String col) throws SQLException {
        String s = rs.getString(col);
        if (s == null || s.isBlank()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(s.trim()).setScale(3, RoundingMode.HALF_UP);
    }

    public static BigDecimal getDecimal(ResultSet rs, int index) throws SQLException {
        String s = rs.getString(index);
        if (s == null || s.isBlank()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(s.trim()).setScale(2, RoundingMode.HALF_UP);
    }
}
