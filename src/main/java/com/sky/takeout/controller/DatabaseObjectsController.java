package com.sky.takeout.controller;

import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * An inspection window onto the schema itself, so the demonstration can show
 * that the tables, indexes, views, function, procedure and triggers described
 * in the Phase 4 submission are really present in the running database rather
 * than only in the script.
 *
 * Everything here is read-only and comes from information_schema.
 */
@RestController
@RequestMapping("/api/admin/db")
public class DatabaseObjectsController {

    private final JdbcTemplate jdbc;

    public DatabaseObjectsController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Schema(String database, List<Map<String, Object>> tables,
                         List<Map<String, Object>> views, List<Map<String, Object>> routines,
                         List<Map<String, Object>> triggers, List<Map<String, Object>> indexes,
                         List<Map<String, Object>> constraints) {}

    @GetMapping("/objects")
    public ApiResponse<Schema> objects() {
        String database = jdbc.queryForObject("SELECT DATABASE()", String.class);

        List<Map<String, Object>> tables = jdbc.queryForList(
                "SELECT t.TABLE_NAME AS table_name, t.TABLE_ROWS AS approx_rows, "
                        + "       (SELECT COUNT(*) FROM information_schema.COLUMNS c "
                        + "         WHERE c.TABLE_SCHEMA = t.TABLE_SCHEMA "
                        + "           AND c.TABLE_NAME = t.TABLE_NAME) AS column_count "
                        + "  FROM information_schema.TABLES t "
                        + " WHERE t.TABLE_SCHEMA = DATABASE() AND t.TABLE_TYPE = 'BASE TABLE' "
                        + " ORDER BY t.TABLE_NAME");

        List<Map<String, Object>> views = jdbc.queryForList(
                "SELECT TABLE_NAME AS view_name, VIEW_DEFINITION AS definition "
                        + "  FROM information_schema.VIEWS "
                        + " WHERE TABLE_SCHEMA = DATABASE() ORDER BY TABLE_NAME");

        List<Map<String, Object>> routines = jdbc.queryForList(
                "SELECT ROUTINE_NAME AS routine_name, ROUTINE_TYPE AS routine_type, "
                        + "       DTD_IDENTIFIER AS returns_type "
                        + "  FROM information_schema.ROUTINES "
                        + " WHERE ROUTINE_SCHEMA = DATABASE() ORDER BY ROUTINE_TYPE, ROUTINE_NAME");

        List<Map<String, Object>> triggers = jdbc.queryForList(
                "SELECT TRIGGER_NAME AS trigger_name, ACTION_TIMING AS timing, "
                        + "       EVENT_MANIPULATION AS event, EVENT_OBJECT_TABLE AS on_table "
                        + "  FROM information_schema.TRIGGERS "
                        + " WHERE TRIGGER_SCHEMA = DATABASE() ORDER BY EVENT_OBJECT_TABLE, ACTION_TIMING");

        List<Map<String, Object>> indexes = jdbc.queryForList(
                "SELECT INDEX_NAME AS index_name, TABLE_NAME AS on_table, "
                        + "       GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS columns, "
                        + "       MAX(NON_UNIQUE) = 0 AS is_unique "
                        + "  FROM information_schema.STATISTICS "
                        + " WHERE TABLE_SCHEMA = DATABASE() "
                        + " GROUP BY TABLE_NAME, INDEX_NAME ORDER BY TABLE_NAME, INDEX_NAME");

        List<Map<String, Object>> constraints = jdbc.queryForList(
                "SELECT CONSTRAINT_NAME AS constraint_name, TABLE_NAME AS on_table, "
                        + "       CONSTRAINT_TYPE AS constraint_type "
                        + "  FROM information_schema.TABLE_CONSTRAINTS "
                        + " WHERE CONSTRAINT_SCHEMA = DATABASE() "
                        + " ORDER BY TABLE_NAME, CONSTRAINT_TYPE, CONSTRAINT_NAME");

        return ApiResponse.ok(new Schema(database, tables, views, routines, triggers, indexes, constraints));
    }

    /** The CHECK constraints, which carry much of the validation in this design. */
    @GetMapping("/checks")
    public ApiResponse<List<Map<String, Object>>> checks() {
        return ApiResponse.ok(jdbc.queryForList(
                "SELECT cc.CONSTRAINT_NAME AS constraint_name, tc.TABLE_NAME AS on_table, "
                        + "       cc.CHECK_CLAUSE AS check_clause "
                        + "  FROM information_schema.CHECK_CONSTRAINTS cc "
                        + "  JOIN information_schema.TABLE_CONSTRAINTS tc "
                        + "    ON tc.CONSTRAINT_SCHEMA = cc.CONSTRAINT_SCHEMA "
                        + "   AND tc.CONSTRAINT_NAME = cc.CONSTRAINT_NAME "
                        + " WHERE cc.CONSTRAINT_SCHEMA = DATABASE() "
                        + " ORDER BY tc.TABLE_NAME, cc.CONSTRAINT_NAME"));
    }

    /** The source of one view, routine or trigger, via SHOW CREATE. */
    @GetMapping("/source/{type}/{name}")
    public ApiResponse<Map<String, String>> source(@PathVariable String type, @PathVariable String name) {
        if (!name.matches("[A-Za-z0-9_]{1,64}")) {
            throw new ApiException("That is not a valid object name");
        }
        String keyword = switch (type.toLowerCase()) {
            case "view" -> "VIEW";
            case "function" -> "FUNCTION";
            case "procedure" -> "PROCEDURE";
            case "trigger" -> "TRIGGER";
            case "table" -> "TABLE";
            default -> throw new ApiException("Unknown object type '" + type + "'");
        };
        // The name is matched against the identifier pattern above before it is
        // used, because SHOW CREATE takes an identifier and not a parameter.
        List<Map<String, Object>> rows = jdbc.queryForList("SHOW CREATE " + keyword + " `" + name + "`");
        if (rows.isEmpty()) {
            throw new ApiException("No " + keyword.toLowerCase() + " named '" + name + "'");
        }
        Map<String, Object> row = rows.get(0);
        String ddl = row.entrySet().stream()
                .filter(entry -> entry.getKey().toLowerCase().startsWith("create"))
                .map(entry -> String.valueOf(entry.getValue()))
                .findFirst()
                .orElse("");
        return ApiResponse.ok(Map.of("name", name, "type", keyword, "ddl", ddl));
    }
}
