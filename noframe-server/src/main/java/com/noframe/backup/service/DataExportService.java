package com.noframe.backup.service;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.backup.vo.ExportDatasetVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 业务数据导出：将常用业务表导出为 CSV / JSON，便于迁移与离线分析。
 * 整库灾备仍以 mysqldump 备份为准。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DataExportService {

    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Map<String, Dataset> DATASETS = createDatasets();

    private final DataSource dataSource;
    private final ObjectMapper objectMapper;

    public List<ExportDatasetVO> datasets() {
        List<ExportDatasetVO> result = new ArrayList<>(DATASETS.size());
        DATASETS.forEach((key, dataset) -> {
            ExportDatasetVO vo = new ExportDatasetVO();
            vo.setKey(key);
            vo.setLabel(dataset.label());
            vo.setDescription(dataset.description());
            result.add(vo);
        });
        return result;
    }

    /**
     * 校验参数并生成下载文件名。
     */
    public String prepare(String key, String format) {
        Dataset dataset = DATASETS.get(key);
        if (dataset == null) {
            throw new BusinessException(400, "不支持的数据集");
        }
        String normalized = normalizeFormat(format);
        return "noframe-" + key + "-" + FILE_STAMP.format(LocalDateTime.now()) + "." + normalized;
    }

    public void export(String key, String format, OutputStream outputStream) throws IOException {
        Dataset dataset = DATASETS.get(key);
        if (dataset == null) {
            throw new BusinessException(400, "不支持的数据集");
        }
        String normalized = normalizeFormat(format);
        String sql = "SELECT * FROM `" + dataset.table() + "` ORDER BY `id`";
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            List<Column> columns = columns(resultSet, dataset.excludedColumns());
            if ("csv".equals(normalized)) {
                writeCsv(resultSet, columns, outputStream);
            } else {
                writeJson(resultSet, columns, outputStream);
            }
        } catch (SQLException e) {
            log.error("导出数据集失败: {}", key, e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "导出失败：" + e.getMessage());
        }
    }

    private void writeCsv(ResultSet resultSet, List<Column> columns, OutputStream outputStream) throws SQLException, IOException {
        // UTF-8 BOM，避免 Excel 打开中文乱码
        outputStream.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        Writer writer = new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8));
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                writer.write(',');
            }
            writer.write(escapeCsv(columns.get(i).label()));
        }
        writer.write("\r\n");
        while (resultSet.next()) {
            for (int i = 0; i < columns.size(); i++) {
                if (i > 0) {
                    writer.write(',');
                }
                writer.write(escapeCsv(stringValue(resultSet.getObject(columns.get(i).index()))));
            }
            writer.write("\r\n");
        }
        writer.flush();
    }

    private void writeJson(ResultSet resultSet, List<Column> columns, OutputStream outputStream) throws SQLException, IOException {
        JsonGenerator generator = objectMapper.getFactory().createGenerator(outputStream);
        generator.writeStartArray();
        while (resultSet.next()) {
            generator.writeStartObject();
            for (Column column : columns) {
                generator.writeFieldName(column.label());
                writeJsonValue(generator, resultSet.getObject(column.index()));
            }
            generator.writeEndObject();
        }
        generator.writeEndArray();
        generator.flush();
    }

    private void writeJsonValue(JsonGenerator generator, Object value) throws IOException {
        if (value == null) {
            generator.writeNull();
        } else if (value instanceof Timestamp timestamp) {
            generator.writeString(DATE_TIME.format(timestamp.toLocalDateTime()));
        } else if (value instanceof LocalDateTime dateTime) {
            generator.writeString(DATE_TIME.format(dateTime));
        } else if (value instanceof java.sql.Date date) {
            generator.writeString(date.toLocalDate().toString());
        } else if (value instanceof Number || value instanceof Boolean) {
            generator.writeObject(value);
        } else if (value instanceof byte[] bytes) {
            generator.writeString(Base64.getEncoder().encodeToString(bytes));
        } else {
            generator.writeString(String.valueOf(value));
        }
    }

    private String stringValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Timestamp timestamp) {
            return DATE_TIME.format(timestamp.toLocalDateTime());
        }
        if (value instanceof LocalDateTime dateTime) {
            return DATE_TIME.format(dateTime);
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().toString();
        }
        if (value instanceof java.util.Date date) {
            return DATE_TIME.format(LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault()));
        }
        if (value instanceof byte[] bytes) {
            return Base64.getEncoder().encodeToString(bytes);
        }
        return String.valueOf(value);
    }

    private String escapeCsv(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }

    private List<Column> columns(ResultSet resultSet, Set<String> excludedColumns) throws SQLException {
        ResultSetMetaData metaData = resultSet.getMetaData();
        List<Column> columns = new ArrayList<>(metaData.getColumnCount());
        for (int i = 1; i <= metaData.getColumnCount(); i++) {
            String label = metaData.getColumnLabel(i);
            if (!excludedColumns.contains(label.toLowerCase(Locale.ROOT))) {
                columns.add(new Column(i, label));
            }
        }
        return columns;
    }

    private String normalizeFormat(String format) {
        String normalized = format == null ? "csv" : format.trim().toLowerCase(Locale.ROOT);
        if (!"csv".equals(normalized) && !"json".equals(normalized)) {
            throw new BusinessException(400, "仅支持 csv 或 json 格式");
        }
        return normalized;
    }

    private static Map<String, Dataset> createDatasets() {
        Map<String, Dataset> map = new LinkedHashMap<>();
        map.put("articles", new Dataset("文章", "文章标题、正文 Markdown、分类与状态", "blog_article", Set.of()));
        map.put("notes", new Dataset("笔记", "学习笔记与正文内容", "blog_note", Set.of()));
        map.put("projects", new Dataset("作品", "作品介绍、链接与展示信息", "blog_project", Set.of()));
        map.put("labs", new Dataset("实验室", "实验项目与说明", "blog_lab", Set.of()));
        map.put("comments", new Dataset("评论", "评论内容、审核状态与关联文章", "blog_comment", Set.of()));
        map.put("users", new Dataset("用户", "账号与资料（不含密码哈希）", "sys_user", Set.of("password")));
        map.put("categories", new Dataset("分类", "文章 / 笔记分类", "blog_category", Set.of()));
        map.put("tags", new Dataset("标签", "文章 / 作品 / 笔记标签", "blog_tag", Set.of()));
        map.put("files", new Dataset("文件", "上传文件记录与地址", "sys_file", Set.of()));
        return map;
    }

    private record Dataset(String label, String description, String table, Set<String> excludedColumns) {
    }

    private record Column(int index, String label) {
    }
}
