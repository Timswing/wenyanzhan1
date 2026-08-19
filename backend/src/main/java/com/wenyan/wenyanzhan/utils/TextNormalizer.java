package com.wenyan.wenyanzhan.utils;

/**
 * 文本标准化（BR-04）：全半角标点归一 + 连续空白折叠 + 首尾空白/末尾标点剥离 + 小写化。
 * 练习主观题判定与背诵挖空判定共用。
 */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalize(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            sb.append(mapChar(input.charAt(i)));
        }
        String s = sb.toString();
        // 连续空白（含全角空格）折叠为单空格
        s = s.replaceAll("\\s+", " ");
        s = s.trim();
        // 末尾标点剥离
        int end = s.length();
        while (end > 0 && isTrailingPunct(s.charAt(end - 1))) {
            end--;
        }
        return s.substring(0, end).toLowerCase();
    }

    private static char mapChar(char c) {
        switch (c) {
            case '，': return ',';
            case '。': return '.';
            case '、': return ',';
            case '；': return ';';
            case '：': return ':';
            case '！': return '!';
            case '？': return '?';
            case '（': return '(';
            case '）': return ')';
            case '《': return '<';
            case '》': return '>';
            case '“':
            case '”': return '"';
            case '‘':
            case '’': return '\'';
            case '\u3000': return ' '; // 全角空格
            default: return c;
        }
    }

    private static boolean isTrailingPunct(char c) {
        return c == ',' || c == '.' || c == ';' || c == ':' || c == '!' || c == '?';
    }
}