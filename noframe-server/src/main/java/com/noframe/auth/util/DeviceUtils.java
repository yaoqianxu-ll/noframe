package com.noframe.auth.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 从 User-Agent 解析设备、系统与浏览器信息。
 */
public final class DeviceUtils {

    private static final Pattern IOS_VERSION = Pattern.compile("(?:iPhone|iPad|iPod).*?OS ([\\d_]+)");
    private static final Pattern ANDROID_VERSION = Pattern.compile("Android ([\\d.]+)");
    private static final Pattern MAC_VERSION = Pattern.compile("Mac OS X ([\\d_]+)");
    private static final Pattern WINDOWS_VERSION = Pattern.compile("Windows NT ([\\d.]+)");

    private DeviceUtils() {
    }

    public record DeviceInfo(String deviceType, String osName, String osVersion, String browserName) {
    }

    public static DeviceInfo parse(String userAgent) {
        String ua = userAgent == null ? "" : userAgent;
        String browser = detectBrowser(ua);

        if (ua.contains("iPhone")) {
            return new DeviceInfo("iPhone", "iOS", match(IOS_VERSION, ua), browser);
        }
        if (ua.contains("iPad")) {
            return new DeviceInfo("iPad", "iOS", match(IOS_VERSION, ua), browser);
        }
        if (ua.contains("iPod")) {
            return new DeviceInfo("iPod", "iOS", match(IOS_VERSION, ua), browser);
        }
        if (ua.contains("Android")) {
            return new DeviceInfo("Android", "Android", match(ANDROID_VERSION, ua), browser);
        }
        if (ua.contains("Windows")) {
            String version = match(WINDOWS_VERSION, ua);
            String osVersion = switch (version) {
                case "10.0" -> "10 / 11";
                case "6.3" -> "8.1";
                case "6.2" -> "8";
                case "6.1" -> "7";
                default -> version;
            };
            return new DeviceInfo("Windows PC", "Windows", osVersion, browser);
        }
        if (ua.contains("Mac OS X") || ua.contains("Macintosh")) {
            return new DeviceInfo("Mac", "macOS", match(MAC_VERSION, ua), browser);
        }
        if (ua.contains("Linux")) {
            return new DeviceInfo("Linux", "Linux", "", browser);
        }
        return new DeviceInfo("未知设备", "未知系统", "", browser);
    }

    private static String detectBrowser(String ua) {
        if (ua.contains("Edg/")) {
            return "Edge " + versionAfter(ua, "Edg/");
        }
        if (ua.contains("OPR/")) {
            return "Opera " + versionAfter(ua, "OPR/");
        }
        if (ua.contains("Firefox/")) {
            return "Firefox " + versionAfter(ua, "Firefox/");
        }
        if (ua.contains("CriOS/")) {
            return "Chrome " + versionAfter(ua, "CriOS/");
        }
        if (ua.contains("Chrome/")) {
            return "Chrome " + versionAfter(ua, "Chrome/");
        }
        if (ua.contains("Safari/") && ua.contains("Version/")) {
            return "Safari " + versionAfter(ua, "Version/");
        }
        return "未知浏览器";
    }

    private static String match(Pattern pattern, String ua) {
        Matcher matcher = pattern.matcher(ua);
        return matcher.find() ? matcher.group(1).replace('_', '.') : "";
    }

    private static String versionAfter(String ua, String token) {
        int index = ua.indexOf(token);
        if (index < 0) {
            return "";
        }
        int start = index + token.length();
        int end = start;
        while (end < ua.length()) {
            char c = ua.charAt(end);
            if (!Character.isDigit(c) && c != '.' && c != '_') {
                break;
            }
            end++;
        }
        return ua.substring(start, end).replace('_', '.');
    }
}
