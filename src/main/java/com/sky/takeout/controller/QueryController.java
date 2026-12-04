package com.sky.takeout.controller;

import com.sky.takeout.common.ApiException;
import com.sky.takeout.common.ApiResponse;
import com.sky.takeout.service.QueryCatalog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.sql.ResultSetMetaData;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The query console required by Step 14: users execute the project's SQL
 * queries and view their results without leaving the application.
 *
 * Only the nine catalogued statements can run. User input is limited to the
 * declared parameters, each converted to its declared type and then bound as a
 * JDBC placeholder, so a value can never become part of the statement text.
 */
@RestController
@RequestMapping("/api/admin/query")
public class QueryController {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final QueryCatalog catalog;
    private final JdbcTemplate jdbc;

    public QueryController(QueryCatalog catalog, JdbcTemplate jdbc) {
        this.catalog = catalog;
        this.jdbc = jdbc;
    }

    public record RunRequest(Map<String, String> params) {}

    public record QueryResult(String id, String title, String question, String features,
                              String sql, List<String> columns, List<List<Object>> rows,
                              int rowCount, long elapsedMs) {}

    /** The catalogue itself, so the UI can render the list and the input form. */
    @GetMapping
    public ApiResponse<List<QueryCatalog.QueryDef>> list() {
        return ApiResponse.ok(catalog.all());
    }

    @PostMapping("/{id}/run")
    public ApiResponse<QueryResult> run(@PathVariable String id,
                                        @RequestBody(required = false) RunRequest body) {
        QueryCatalog.QueryDef query = catalog.byId(id);
        if (query == null) {
            throw new ApiException("There is no query with id '" + id + "'");
        }
        Map<String, String> supplied = (body == null || body.params() == null)
                ? Map.of() : body.params();

        Object[] bound = new Object[query.params().size()];
        for (int i = 0; i < query.params().size(); i++) {
            QueryCatalog.Param param = query.params().get(i);
            String raw = supplied.getOrDefault(param.name(), param.defaultValue());
            bound[i] = convert(param, raw);
        }

        long started = System.nanoTime();
        List<String> columns = new ArrayList<>();
        List<List<Object>> rows = jdbc.query(query.sql(), bound, (rs, rowNum) -> {
            ResultSetMetaData meta = rs.getMetaData();
            if (columns.isEmpty()) {
                for (int c = 1; c <= meta.getColumnCount(); c++) {
                    columns.add(meta.getColumnLabel(c));
                }
            }
            List<Object> row = new ArrayList<>(columns.size());
            for (int c = 1; c <= meta.getColumnCount(); c++) {
                Object value = rs.getObject(c);
                row.add(value == null ? null : String.valueOf(value));
            }
            return row;
        });
        long elapsedMs = (System.nanoTime() - started) / 1_000_000;

        // An empty result set still has a shape worth showing.
        if (columns.isEmpty()) {
            columns.addAll(columnNamesOf(query.sql(), bound));
        }
        return ApiResponse.ok(new QueryResult(query.id(), query.title(), query.question(),
                query.features(), query.sql(), columns, rows, rows.size(), elapsedMs));
    }

    /** Reads the column labels when the query returned no rows. */
    private List<String> columnNamesOf(String sql, Object[] bound) {
        return jdbc.query(sql + " LIMIT 0", bound, rs -> {
            List<String> names = new ArrayList<>();
            ResultSetMetaData meta = rs.getMetaData();
            for (int c = 1; c <= meta.getColumnCount(); c++) {
                names.add(meta.getColumnLabel(c));
            }
            return names;
        });
    }

    /**
     * Converts one supplied value to the type the parameter declares. A bad
     * value is reported by name so the person running the query can see which
     * input was wrong -- this is the invalid-input path demonstrated in the
     * presentation.
     */
    private Object convert(QueryCatalog.Param param, String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            throw new ApiException(param.label() + " is required");
        }
        try {
            return switch (param.type()) {
                case "integer" -> Integer.valueOf(value);
                case "decimal" -> new BigDecimal(value);
                case "date" -> LocalDate.parse(value);
                case "datetime" -> LocalDateTime.parse(value.replace('T', ' '), DATE_TIME);
                default -> value;
            };
        } catch (NumberFormatException e) {
            throw new ApiException(param.label() + " must be a number, but was '" + value + "'");
        } catch (Exception e) {
            String expected = "date".equals(param.type()) ? "YYYY-MM-DD" : "YYYY-MM-DD HH:MM:SS";
            throw new ApiException(param.label() + " must look like " + expected
                    + ", but was '" + value + "'");
        }
    }
}
