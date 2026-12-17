package com.noframe.backup.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.backup.entity.SysBackupDrill;
import com.noframe.backup.mapper.SysBackupDrillMapper;
import com.noframe.backup.vo.BackupDrillVO;
import com.noframe.backup.vo.BackupOverviewVO;
import com.noframe.backup.vo.BackupVO;
import com.noframe.backup.vo.RestoreResultVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.config.NoframeProperties;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * 数据库备份与恢复：调用 mysqldump / mysql 客户端，备份文件统一存放于配置目录。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BackupService {

    private static final Pattern SAFE_NAME = Pattern.compile("^noframe-[A-Za-z0-9._-]+\\.sql\\.gz$");
    private static final Pattern JDBC_URL = Pattern.compile("jdbc:mysql://([^/:?]+)(?::(\\d+))?/([^?;/]+)");
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final DateTimeFormatter DRILL_DB_STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String PANEL_PREFIX = "noframe-panel-";
    private static final String SCHEDULED_PREFIX = "noframe-scheduled-";
    private static final String SNAPSHOT_PREFIX = "noframe-pre-restore-";
    private static final String DRILL_DB_PREFIX = "noframe_drill_";
    private static final int MAX_ERROR_LENGTH = 500;
    private static final long TOOL_CHECK_TTL_MILLIS = 60_000L;

    private final NoframeProperties properties;
    private final DataSourceProperties dataSourceProperties;
    private final SysBackupDrillMapper drillMapper;
    private final MeterRegistry meterRegistry;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger lastDrillSuccess = new AtomicInteger(-1);
    private volatile Boolean toolAvailable;
    private volatile long toolCheckedAt;

    @PostConstruct
    public void initMetrics() {
        Gauge.builder("noframe.backup.drill.success", lastDrillSuccess, AtomicInteger::get)
                .description("最近一次备份还原演练是否成功：1 成功，0 失败，-1 未执行")
                .register(meterRegistry);
    }

    public BackupOverviewVO overview() {
        Path dir = backupDir();
        BackupOverviewVO overview = new BackupOverviewVO();
        overview.setItems(listFiles(dir));
        overview.setRetentionDays(properties.getBackup().getRetentionDays());
        overview.setDirectory(dir.toString());
        overview.setToolAvailable(isToolAvailable());
        List<SysBackupDrill> drills = drillMapper.selectList(new LambdaQueryWrapper<SysBackupDrill>()
                .orderByDesc(SysBackupDrill::getCreateTime)
                .last("LIMIT 10"));
        List<BackupDrillVO> drillVOs = drills.stream().map(this::toDrillVO).toList();
        overview.setRecentDrills(drillVOs);
        overview.setLastDrill(drillVOs.isEmpty() ? null : drillVOs.get(0));
        return overview;
    }

    public BackupVO create() {
        acquireLock();
        try {
            return doCreate(nextFileName(PANEL_PREFIX), properties.getBackup().getRetentionDays());
        } finally {
            running.set(false);
        }
    }

    /**
     * 定时任务触发的备份：使用任务配置的保留天数清理过期文件。
     */
    public BackupVO createScheduled(int retentionDays) {
        acquireLock();
        try {
            return doCreate(nextFileName(SCHEDULED_PREFIX), retentionDays);
        } finally {
            running.set(false);
        }
    }

    public RestoreResultVO restore(String name, String confirm) {
        Path file = resolveExisting(name);
        if (!name.equals(confirm)) {
            throw new BusinessException(400, "请输入完整备份文件名以确认恢复");
        }
        acquireLock();
        try {
            String snapshot = nextFileName(SNAPSHOT_PREFIX);
            doCreate(snapshot, properties.getBackup().getRetentionDays());
            executeRestore(file);
            log.info("数据库恢复完成: {}（恢复前快照 {}）", file.getFileName(), snapshot);
            RestoreResultVO result = new RestoreResultVO();
            result.setSnapshot(snapshot);
            return result;
        } finally {
            running.set(false);
        }
    }

    /**
     * 还原演练：把备份恢复到临时数据库，校验表数量与核心表行数后自动删除临时库。
     * name 为空时使用最新备份。
     */
    public BackupDrillVO drill(String name) {
        Path file;
        if (StringUtils.hasText(name)) {
            file = resolveExisting(name);
        } else {
            List<BackupVO> items = listFiles(backupDir());
            if (items.isEmpty()) {
                throw new BusinessException(ResultCode.NOT_FOUND, "暂无可演练的备份文件");
            }
            file = resolveExisting(items.get(0).getName());
        }
        acquireLock();
        long startedAt = System.currentTimeMillis();
        String tempDatabase = DRILL_DB_PREFIX + DRILL_DB_STAMP.format(LocalDateTime.now())
                + "_" + Integer.toHexString(ThreadLocalRandom.current().nextInt(0x100000, 0xFFFFFF));
        DbInfo db = drillDbInfo();
        int tableCount = 0;
        long totalRows = 0;
        String status = "SUCCESS";
        String message;
        try {
            createDrillDatabase(db, tempDatabase);
            restoreIntoDatabase(file, db, tempDatabase);
            tableCount = queryTableCount(db, tempDatabase);
            totalRows = queryCoreRows(db, tempDatabase);
            if (tableCount < 10) {
                throw new BusinessException(ResultCode.INTERNAL_ERROR, "恢复后的表数量异常：" + tableCount);
            }
            if (totalRows <= 0) {
                throw new BusinessException(ResultCode.INTERNAL_ERROR, "核心表数据为空，备份可能不可用");
            }
            message = "恢复成功：共 " + tableCount + " 张表，核心表 " + totalRows + " 行";
            log.info("备份还原演练成功: {}，临时库 {}，{} 表 / {} 行",
                    file.getFileName(), tempDatabase, tableCount, totalRows);
        } catch (Exception e) {
            status = "FAILED";
            message = truncateMessage(e.getMessage() == null ? "还原演练失败" : e.getMessage());
            log.warn("备份还原演练失败: {}", file.getFileName(), e);
        } finally {
            dropDrillDatabase(db, tempDatabase);
            running.set(false);
        }
        long durationMs = System.currentTimeMillis() - startedAt;
        SysBackupDrill record = new SysBackupDrill();
        record.setBackupName(file.getFileName().toString());
        record.setStatus(status);
        record.setMessage(message);
        record.setTableCount(tableCount);
        record.setTotalRows(totalRows);
        record.setDurationMs(durationMs);
        drillMapper.insert(record);
        lastDrillSuccess.set("SUCCESS".equals(status) ? 1 : 0);
        if ("FAILED".equals(status)) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "还原演练失败：" + message);
        }
        return toDrillVO(record);
    }

    /**
     * 定时任务调用：演练最新一份备份。
     */
    public BackupDrillVO drillLatest() {
        return drill(null);
    }

    private void createDrillDatabase(DbInfo db, String database) {
        runSql(db, "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci",
                null, 60, "创建演练临时库失败");
    }

    private void restoreIntoDatabase(Path file, DbInfo db, String database) {
        Path errorFile = null;
        try {
            errorFile = Files.createTempFile("noframe-drill-", ".log");
            List<String> command = clientCommand("mysql", db, true);
            command.add(database);
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.redirectError(errorFile.toFile());
            builder.environment().put("MYSQL_PWD", db.password());
            Process process = builder.start();
            try (InputStream input = new GZIPInputStream(Files.newInputStream(file));
                 OutputStream stdin = process.getOutputStream()) {
                input.transferTo(stdin);
            }
            waitFor(process, 10, TimeUnit.MINUTES, "还原演练导入超时");
            if (process.exitValue() != 0) {
                throw new BusinessException(ResultCode.INTERNAL_ERROR,
                        "还原演练导入失败：" + errorMessage(errorFile, process.exitValue()));
            }
        } catch (IOException e) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "还原演练导入失败：" + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "还原演练被中断");
        } finally {
            if (errorFile != null) {
                deleteQuietly(errorFile);
            }
        }
    }

    private int queryTableCount(DbInfo db, String database) {
        String output = runSql(db,
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '" + database + "'",
                null, 60, "校验演练临时库失败");
        return Integer.parseInt(output);
    }

    private long queryCoreRows(DbInfo db, String database) {
        String output = runSql(db,
                "SELECT (SELECT COUNT(*) FROM sys_user) + (SELECT COUNT(*) FROM blog_article)"
                        + " + (SELECT COUNT(*) FROM blog_comment) + (SELECT COUNT(*) FROM blog_note)"
                        + " + (SELECT COUNT(*) FROM chat_message)",
                database, 60, "校验核心表数据失败");
        return Long.parseLong(output);
    }

    private String runSql(DbInfo db, String sql, String database, long timeoutSeconds, String failureMessage) {
        Path errorFile = null;
        try {
            errorFile = Files.createTempFile("noframe-drill-", ".log");
            List<String> command = clientCommand("mysql", db, false);
            command.add("--batch");
            command.add("--skip-column-names");
            if (StringUtils.hasText(database)) {
                command.add(database);
            }
            command.add("--execute=" + sql);
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.redirectError(errorFile.toFile());
            builder.environment().put("MYSQL_PWD", db.password());
            Process process = builder.start();
            waitFor(process, timeoutSeconds, TimeUnit.SECONDS, failureMessage + "超时");
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (process.exitValue() != 0) {
                throw new BusinessException(ResultCode.INTERNAL_ERROR,
                        failureMessage + "：" + errorMessage(errorFile, process.exitValue()));
            }
            return output;
        } catch (IOException e) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, failureMessage + "：" + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ResultCode.INTERNAL_ERROR, failureMessage + "被中断");
        } finally {
            if (errorFile != null) {
                deleteQuietly(errorFile);
            }
        }
    }

    private void dropDrillDatabase(DbInfo db, String database) {
        try {
            runSql(db, "DROP DATABASE IF EXISTS `" + database + "`", null, 60, "删除演练临时库失败");
        } catch (RuntimeException e) {
            log.warn("删除演练临时库失败: {}，{}", database, e.getMessage());
        }
    }

    private DbInfo drillDbInfo() {
        DbInfo base = dbInfo();
        String username = StringUtils.hasText(properties.getBackup().getVerifyUsername())
                ? properties.getBackup().getVerifyUsername()
                : base.username();
        String password = StringUtils.hasText(properties.getBackup().getVerifyUsername())
                ? properties.getBackup().getVerifyPassword()
                : base.password();
        return new DbInfo(base.host(), base.port(), base.database(), username, password);
    }

    private BackupDrillVO toDrillVO(SysBackupDrill record) {
        BackupDrillVO vo = new BackupDrillVO();
        vo.setId(record.getId());
        vo.setBackupName(record.getBackupName());
        vo.setStatus(record.getStatus());
        vo.setMessage(record.getMessage());
        vo.setTableCount(record.getTableCount());
        vo.setTotalRows(record.getTotalRows());
        vo.setDurationMs(record.getDurationMs());
        vo.setCreateTime(record.getCreateTime());
        return vo;
    }

    private String truncateMessage(String message) {
        return message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message;
    }

    public Path resolveDownload(String name) {
        return resolveExisting(name);
    }

    public void delete(String name) {
        if (running.get()) {
            throw new BusinessException(409, "备份或恢复任务进行中，暂不能删除");
        }
        Path file = resolveExisting(name);
        try {
            Files.delete(file);
            log.info("备份文件已删除: {}", file.getFileName());
        } catch (IOException e) {
            log.error("删除备份文件失败", e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "删除备份文件失败");
        }
    }

    private void acquireLock() {
        if (!running.compareAndSet(false, true)) {
            throw new BusinessException(409, "已有备份或恢复任务正在进行，请稍后重试");
        }
    }

    private BackupVO doCreate(String fileName, int retentionDays) {
        Path dir = ensureDir();
        Path target = dir.resolve(fileName);
        Path temp = dir.resolve(fileName + ".part");
        Path errorFile = null;
        boolean success = false;
        try {
            errorFile = Files.createTempFile("noframe-dump-", ".log");
            ProcessBuilder builder = new ProcessBuilder(dumpCommand());
            builder.redirectError(errorFile.toFile());
            builder.environment().put("MYSQL_PWD", dbInfo().password());
            Process process = builder.start();
            try (OutputStream fileOut = Files.newOutputStream(temp);
                 GZIPOutputStream gzipOut = new GZIPOutputStream(fileOut)) {
                process.getInputStream().transferTo(gzipOut);
            }
            waitFor(process, 10, TimeUnit.MINUTES, "数据库导出超时");
            if (process.exitValue() != 0) {
                throw new BusinessException(ResultCode.INTERNAL_ERROR, "备份失败：" + errorMessage(errorFile, process.exitValue()));
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            success = true;
            cleanupExpired(dir, retentionDays);
            log.info("数据库备份完成: {}", target);
            return toVO(target);
        } catch (IOException e) {
            log.error("数据库备份失败", e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "备份失败：" + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "备份被中断");
        } finally {
            if (!success) {
                deleteQuietly(temp);
            }
            if (errorFile != null) {
                deleteQuietly(errorFile);
            }
        }
    }

    private void executeRestore(Path file) {
        Path errorFile = null;
        try {
            errorFile = Files.createTempFile("noframe-restore-", ".log");
            ProcessBuilder builder = new ProcessBuilder(restoreCommand());
            builder.redirectError(errorFile.toFile());
            builder.environment().put("MYSQL_PWD", dbInfo().password());
            Process process = builder.start();
            try (InputStream input = new GZIPInputStream(Files.newInputStream(file));
                 OutputStream stdin = process.getOutputStream()) {
                input.transferTo(stdin);
            }
            waitFor(process, 10, TimeUnit.MINUTES, "数据库恢复超时");
            if (process.exitValue() != 0) {
                throw new BusinessException(ResultCode.INTERNAL_ERROR, "恢复失败：" + errorMessage(errorFile, process.exitValue()));
            }
        } catch (IOException e) {
            log.error("数据库恢复失败", e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "恢复失败：" + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "恢复被中断");
        } finally {
            if (errorFile != null) {
                deleteQuietly(errorFile);
            }
        }
    }

    private List<String> dumpCommand() {
        DbInfo db = dbInfo();
        List<String> command = clientCommand("mysqldump", db, false);
        command.add("--single-transaction");
        command.add("--routines");
        command.add("--triggers");
        command.add("--default-character-set=utf8mb4");
        command.add("--no-tablespaces");
        command.add("--set-gtid-purged=OFF");
        command.add(db.database());
        return command;
    }

    private List<String> restoreCommand() {
        DbInfo db = dbInfo();
        List<String> command = clientCommand("mysql", db, true);
        command.add(db.database());
        return command;
    }

    /**
     * 组装 mysql 客户端命令。docker 模式下通过 -e MYSQL_PWD 把连接密码以环境变量注入容器，
     * 既避免依赖容器自身的 MYSQL_USER 等初始化变量，也不会出现在进程参数里。
     */
    private List<String> clientCommand(String binary, DbInfo db, boolean interactive) {
        String container = properties.getBackup().getDockerContainer();
        List<String> command = new ArrayList<>();
        if (StringUtils.hasText(container)) {
            command.add("docker");
            command.add("exec");
            if (interactive) {
                command.add("-i");
            }
            command.add("-e");
            command.add("MYSQL_PWD");
            command.add(container.trim());
            command.add(binary);
            command.add("--protocol=TCP");
            command.add("--host=127.0.0.1");
            command.add("--port=3306");
        } else {
            command.add(binary);
            command.add("--protocol=TCP");
            command.add("--host=" + db.host());
            command.add("--port=" + db.port());
        }
        command.add("--user=" + db.username());
        return command;
    }

    private boolean usesDocker() {
        return StringUtils.hasText(properties.getBackup().getDockerContainer());
    }

    private List<BackupVO> listFiles(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(Files::isRegularFile)
                    .filter(path -> isSafeName(path.getFileName().toString()))
                    .map(this::toVO)
                    .sorted(Comparator.comparing(BackupVO::getCreateTime).reversed())
                    .toList();
        } catch (IOException e) {
            log.error("读取备份目录失败", e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "读取备份目录失败");
        }
    }

    private BackupVO toVO(Path path) {
        BackupVO vo = new BackupVO();
        String name = path.getFileName().toString();
        vo.setName(name);
        vo.setSize(sizeOf(path));
        vo.setCreateTime(lastModified(path));
        if (name.startsWith(PANEL_PREFIX)) {
            vo.setType("manual");
        } else if (name.startsWith(SCHEDULED_PREFIX)) {
            vo.setType("scheduled");
        } else if (name.startsWith(SNAPSHOT_PREFIX)) {
            vo.setType("snapshot");
        } else {
            vo.setType("auto");
        }
        return vo;
    }

    private long sizeOf(Path path) {
        try {
            return Files.size(path);
        } catch (IOException e) {
            return 0L;
        }
    }

    private LocalDateTime lastModified(Path path) {
        try {
            return LocalDateTime.ofInstant(Files.getLastModifiedTime(path).toInstant(), ZoneId.systemDefault());
        } catch (IOException e) {
            return LocalDateTime.now();
        }
    }

    private Path resolveExisting(String name) {
        if (!isSafeName(name)) {
            throw new BusinessException(400, "备份文件名不合法");
        }
        Path dir = backupDir();
        Path file = dir.resolve(name).normalize();
        if (!file.startsWith(dir) || !Files.isRegularFile(file)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "备份文件不存在");
        }
        return file;
    }

    private String nextFileName(String prefix) {
        ensureDir();
        String base = prefix + FILE_STAMP.format(LocalDateTime.now());
        Path dir = backupDir();
        String name = base + ".sql.gz";
        int sequence = 2;
        while (Files.exists(dir.resolve(name))) {
            name = base + "-" + sequence + ".sql.gz";
            sequence++;
        }
        return name;
    }

    private Path backupDir() {
        return Paths.get(properties.getBackup().getDir()).toAbsolutePath().normalize();
    }

    private Path ensureDir() {
        Path dir = backupDir();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            log.error("创建备份目录失败: {}", dir, e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "无法创建备份目录");
        }
        return dir;
    }

    private void cleanupExpired(Path dir, int retentionDays) {
        if (retentionDays <= 0) {
            return;
        }
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile)
                    .filter(path -> isSafeName(path.getFileName().toString()))
                    .filter(path -> lastModified(path).isBefore(cutoff))
                    .forEach(this::deleteQuietly);
        } catch (IOException e) {
            log.warn("清理过期备份失败: {}", e.getMessage());
        }
    }

    private boolean isToolAvailable() {
        long now = System.currentTimeMillis();
        Boolean cached = toolAvailable;
        if (cached != null && now - toolCheckedAt < TOOL_CHECK_TTL_MILLIS) {
            return cached;
        }
        boolean available;
        try {
            List<String> command = usesDocker()
                    ? List.of("docker", "exec", properties.getBackup().getDockerContainer().trim(), "mysqldump", "--version")
                    : List.of("mysqldump", "--version");
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            if (!process.waitFor(4, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                available = false;
            } else {
                available = process.exitValue() == 0;
            }
        } catch (Exception e) {
            available = false;
        }
        toolAvailable = available;
        toolCheckedAt = now;
        return available;
    }

    private void waitFor(Process process, long timeout, TimeUnit unit, String message) throws InterruptedException {
        if (!process.waitFor(timeout, unit)) {
            process.destroyForcibly();
            throw new BusinessException(ResultCode.INTERNAL_ERROR, message);
        }
    }

    private String errorMessage(Path errorFile, int exitCode) {
        try {
            String text = Files.readString(errorFile, StandardCharsets.UTF_8).trim();
            if (text.isEmpty()) {
                return "命令退出码 " + exitCode;
            }
            if (text.length() > MAX_ERROR_LENGTH) {
                text = text.substring(text.length() - MAX_ERROR_LENGTH);
            }
            return text.replaceAll("\\s+", " ");
        } catch (IOException e) {
            return "命令退出码 " + exitCode;
        }
    }

    private boolean isSafeName(String name) {
        return SAFE_NAME.matcher(name).matches();
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // 清理失败不影响主流程
        }
    }

    private DbInfo dbInfo() {
        String url = dataSourceProperties.getUrl();
        Matcher matcher = JDBC_URL.matcher(url == null ? "" : url);
        if (!matcher.find()) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "无法解析数据库连接地址");
        }
        int port = matcher.group(2) == null ? 3306 : Integer.parseInt(matcher.group(2));
        return new DbInfo(matcher.group(1), port, matcher.group(3),
                dataSourceProperties.getUsername(), dataSourceProperties.getPassword());
    }

    private record DbInfo(String host, int port, String database, String username, String password) {
    }
}
