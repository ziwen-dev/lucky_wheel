package com.company.luckywheel.repository;

import com.company.luckywheel.model.ThemeSetting;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import javax.annotation.PostConstruct;
import java.util.List;

@Repository
public class ThemeSettingRepository {
    private static final String THEME_KEY = "lottery_theme";

    private final JdbcTemplate jdbcTemplate;

    public ThemeSettingRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void initTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS app_setting (" +
                "setting_key VARCHAR(64) NOT NULL," +
                "setting_value TEXT DEFAULT NULL," +
                "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "PRIMARY KEY (setting_key)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
    }

    public ThemeSetting getTheme() {
        List<String> values = jdbcTemplate.query(
                "SELECT setting_value FROM app_setting WHERE setting_key = ?",
                (rs, rowNum) -> rs.getString("setting_value"),
                THEME_KEY);
        if (values.isEmpty() || values.get(0) == null || values.get(0).trim().length() == 0) {
            return defaults();
        }
        return fromStoredValue(values.get(0));
    }

    public ThemeSetting saveTheme(ThemeSetting theme) {
        ThemeSetting normalized = normalize(theme);
        jdbcTemplate.update(
                "INSERT INTO app_setting (setting_key, setting_value) VALUES (?, ?) " +
                        "ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)",
                THEME_KEY, toStoredValue(normalized));
        return normalized;
    }

    private ThemeSetting defaults() {
        ThemeSetting theme = new ThemeSetting();
        theme.setTitle("公司团建幸运大转盘");
        theme.setSubtitle("输入姓名，开启今日好运");
        theme.setStartButtonText("开始抽奖");
        theme.setPrimaryColor("#c91422");
        theme.setAccentColor("#ffd45c");
        theme.setBackgroundImageUrl("");
        return theme;
    }

    private ThemeSetting normalize(ThemeSetting source) {
        ThemeSetting defaults = defaults();
        ThemeSetting theme = new ThemeSetting();
        theme.setTitle(valueOrDefault(source == null ? null : source.getTitle(), defaults.getTitle()));
        theme.setSubtitle(valueOrDefault(source == null ? null : source.getSubtitle(), defaults.getSubtitle()));
        theme.setStartButtonText(valueOrDefault(source == null ? null : source.getStartButtonText(), defaults.getStartButtonText()));
        theme.setPrimaryColor(colorOrDefault(source == null ? null : source.getPrimaryColor(), defaults.getPrimaryColor()));
        theme.setAccentColor(colorOrDefault(source == null ? null : source.getAccentColor(), defaults.getAccentColor()));
        theme.setBackgroundImageUrl(valueOrDefault(source == null ? null : source.getBackgroundImageUrl(), ""));
        return theme;
    }

    private ThemeSetting fromStoredValue(String value) {
        ThemeSetting theme = defaults();
        String[] parts = value.split("\\n", -1);
        for (String part : parts) {
            int split = part.indexOf('=');
            if (split <= 0) {
                continue;
            }
            String key = part.substring(0, split);
            String fieldValue = decode(part.substring(split + 1));
            if ("title".equals(key)) {
                theme.setTitle(fieldValue);
            } else if ("subtitle".equals(key)) {
                theme.setSubtitle(fieldValue);
            } else if ("startButtonText".equals(key)) {
                theme.setStartButtonText(fieldValue);
            } else if ("primaryColor".equals(key)) {
                theme.setPrimaryColor(fieldValue);
            } else if ("accentColor".equals(key)) {
                theme.setAccentColor(fieldValue);
            } else if ("backgroundImageUrl".equals(key)) {
                theme.setBackgroundImageUrl(fieldValue);
            }
        }
        return normalize(theme);
    }

    private String toStoredValue(ThemeSetting theme) {
        return "title=" + encode(theme.getTitle()) + "\n" +
                "subtitle=" + encode(theme.getSubtitle()) + "\n" +
                "startButtonText=" + encode(theme.getStartButtonText()) + "\n" +
                "primaryColor=" + encode(theme.getPrimaryColor()) + "\n" +
                "accentColor=" + encode(theme.getAccentColor()) + "\n" +
                "backgroundImageUrl=" + encode(theme.getBackgroundImageUrl());
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.trim().length() == 0 ? fallback : value.trim();
    }

    private String colorOrDefault(String value, String fallback) {
        String color = valueOrDefault(value, fallback);
        return color.matches("^#[0-9a-fA-F]{6}$") ? color : fallback;
    }

    private String encode(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\n", "\\n").replace("=", "\\e");
    }

    private String decode(String value) {
        StringBuilder result = new StringBuilder();
        boolean escaping = false;
        for (int i = 0; i < value.length(); i += 1) {
            char current = value.charAt(i);
            if (escaping) {
                result.append(current == 'n' ? '\n' : current == 'e' ? '=' : current);
                escaping = false;
            } else if (current == '\\') {
                escaping = true;
            } else {
                result.append(current);
            }
        }
        if (escaping) {
            result.append('\\');
        }
        return result.toString();
    }
}
