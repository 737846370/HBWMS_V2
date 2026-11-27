package cn.hbwms.core.theme;

import cn.hbwms.core.support.BusinessException;

public enum Theme {
    GRID("grid", "国网绿", "深绿导航与青绿色操作按钮"),
    INDUSTRIAL("industrial", "工业风", "石墨灰导航与琥珀色操作按钮"),
    TECHNOLOGY("technology", "科技风", "深蓝导航与亮蓝色操作按钮");

    private final String key;
    private final String label;
    private final String description;

    Theme(String key, String label, String description) {
        this.key = key;
        this.label = label;
        this.description = description;
    }

    public String getKey() { return key; }
    public String getLabel() { return label; }
    public String getDescription() { return description; }

    public static Theme fromKey(String key) {
        for (Theme theme : values()) if (theme.key.equals(key)) return theme;
        throw new BusinessException("请选择有效的框架主题");
    }
}