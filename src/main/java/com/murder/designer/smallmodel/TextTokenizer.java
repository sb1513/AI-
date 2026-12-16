package com.murder.designer.smallmodel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 中文感知分词器：供 TF-IDF 相似度类小模型使用。
 * <p>
 * 大模型生成的中文文本通常<b>不含空格</b>，若仅按空白/标点切分，整句会坍缩为单个 token，
 * 导致任意两段文本之间几乎不存在共现词，余弦相似度恒为 0。因此本分词器对：
 * <ul>
 *   <li>连续 CJK（中文）字符串 → 按「字符二元组（bigram）」切分，如 {@code 咖啡杯} → {@code 咖啡, 啡杯}；</li>
 *   <li>连续字母/数字串 → 按整词切分（统一小写），如 {@code cyanide} → {@code cyanide}。</li>
 * </ul>
 * 标点与空白一律忽略。bigram 是中文文本相似度计算的标准轻量方案，可避免单字切分带来的
 * 过度共现（如 "的/在/了" 到处出现）导致信号被淹没。
 * </p>
 */
public final class TextTokenizer {

    private static final Pattern RUN = Pattern.compile("[\\u4e00-\\u9fff]+|[a-zA-Z0-9_]+");
    private static final Pattern CJK = Pattern.compile("[\\u4e00-\\u9fff]");

    private TextTokenizer() {
    }

    /**
     * 将文本切分为 token 列表（保留重复，用于 TF 统计）。
     *
     * @param text 任意文本，可为 null
     * @return token 列表（空文本或 null 返回空列表）
     */
    public static List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> tokens = new ArrayList<>();
        Matcher m = RUN.matcher(text);
        while (m.find()) {
            String run = m.group();
            if (CJK.matcher(run).find()) {
                if (run.length() == 1) {
                    tokens.add(run);
                } else {
                    for (int i = 0; i < run.length() - 1; i++) {
                        tokens.add(run.substring(i, i + 2));
                    }
                }
            } else {
                tokens.add(run.toLowerCase());
            }
        }
        return tokens;
    }

    /**
     * 将文本切分为去重的 token 集合。
     */
    public static Set<String> tokenSet(String text) {
        return new HashSet<>(tokenize(text));
    }
}
