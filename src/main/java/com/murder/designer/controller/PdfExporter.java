package com.murder.designer.controller;

import com.lowagie.text.*;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfWriter;
import com.murder.designer.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

/**
 * 剧本 PDF 导出器（OpenPDF）。
 * <p>
 * 中文字体：使用系统 STSong-Light（Adobe-GB1），避免中文乱码。
 * 所有文本在写入 PDF 前统一清洗，去除大模型可能产出的 Markdown / HTML / LaTeX 标记符号（&lt;&gt;、$$、**、#、` 等）。
 * </p>
 */
public final class PdfExporter {

    private static final Logger log = LoggerFactory.getLogger(PdfExporter.class);

    private PdfExporter() {}

    public static byte[] export(ScriptPackage pkg) {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter writer = PdfWriter.getInstance(doc, bos);
            doc.open();

            BaseFont bf = BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", BaseFont.NOT_EMBEDDED);
            Font titleFont = new Font(bf, 26, Font.BOLD);
            Font subtitleFont = new Font(bf, 14, Font.NORMAL);
            Font coverMetaFont = new Font(bf, 12, Font.NORMAL);
            Font tocFont = new Font(bf, 12, Font.NORMAL);
            Font headingFont = new Font(bf, 16, Font.BOLD);
            Font bodyFont = new Font(bf, 11, Font.NORMAL);
            Font smallFont = new Font(bf, 10, Font.NORMAL);

            com.murder.designer.model.Meta meta = pkg.meta();

            // ── 封面页 ──
            // 顶部留白
            for (int i = 0; i < 6; i++) {
                doc.add(new Paragraph(" ", bodyFont));
            }
            Paragraph coverTitle = new Paragraph(clean(meta.title()), titleFont);
            coverTitle.setAlignment(Element.ALIGN_CENTER);
            doc.add(coverTitle);
            doc.add(new Paragraph(" ", bodyFont));
            Paragraph coverSubtitle = new Paragraph("AI 剧本杀智能设计系统", subtitleFont);
            coverSubtitle.setAlignment(Element.ALIGN_CENTER);
            doc.add(coverSubtitle);
            doc.add(new Paragraph(" ", bodyFont));
            doc.add(new Paragraph(" ", bodyFont));
            // 封面信息
            Paragraph coverInfo = new Paragraph();
            coverInfo.setAlignment(Element.ALIGN_CENTER);
            coverInfo.add(new Phrase("题材：" + clean(meta.theme()) + "\n", coverMetaFont));
            coverInfo.add(new Phrase("时代：" + clean(meta.era()) + "\n", coverMetaFont));
            coverInfo.add(new Phrase("玩家人数：" + meta.playerCount() + " 人\n", coverMetaFont));
            coverInfo.add(new Phrase("游戏时长：" + meta.durationHours() + " 小时\n", coverMetaFont));
            coverInfo.add(new Phrase("难度：" + difficultyLabel(meta.difficulty().level()) + "（" + meta.difficulty().stars() + "星）\n", coverMetaFont));
            coverInfo.add(new Phrase("逻辑评分：" + meta.logicScore() + "\n", coverMetaFont));
            coverInfo.add(new Phrase("生成模式：" + modeLabel(meta.mode()) + "\n", coverMetaFont));
            coverInfo.add(new Phrase("生成时间：" + meta.generatedAt(), coverMetaFont));
            doc.add(coverInfo);
            doc.newPage();

            // ── 目录页 ──
            Paragraph tocTitle = new Paragraph("目  录", headingFont);
            tocTitle.setAlignment(Element.ALIGN_CENTER);
            doc.add(tocTitle);
            doc.add(new Paragraph(" ", bodyFont));

            String[] tocSections = {
                "一、角色列表",
                "二、案件真相",
                "三、时间线",
                "四、线索卡",
                "五、角色个人剧本",
                "六、主持人手册",
                "七、结局分支"
            };
            for (String section : tocSections) {
                doc.add(new Paragraph("    " + section, tocFont));
            }
            doc.add(new Paragraph(" ", bodyFont));
            doc.newPage();

            // ── 正文 ──
            // 标题
            Paragraph title = new Paragraph(clean(meta.title()), titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);
            doc.add(new Paragraph(" ", bodyFont));

            // 元信息
            doc.add(new Paragraph("题材：" + clean(meta.theme()) + "  |  时代：" + clean(meta.era())
                + "  |  人数：" + meta.playerCount() + "  |  时长：" + meta.durationHours() + "小时"
                + "  |  难度：" + meta.difficulty().level() + "（" + meta.difficulty().stars() + "星）"
                + "  |  逻辑评分：" + meta.logicScore(), smallFont));
            doc.add(new Paragraph(" ", bodyFont));

            // 角色
            doc.add(new Paragraph("一、角色列表", headingFont));
            for (GameCharacter c : pkg.characters()) {
                String roleTag = switch (c.roleType()) {
                    case VICTIM -> "【受害者】";
                    case MURDERER -> "【凶手】";
                    case NORMAL -> "【嫌疑人】";
                };
                doc.add(new Paragraph(roleTag + " " + clean(c.name()) + "（" + c.age() + "岁，" + clean(c.gender()) + "，" + clean(c.occupation()) + "）", bodyFont));
                doc.add(new Paragraph("    外貌：" + clean(c.appearance()), smallFont));
                doc.add(new Paragraph("    性格：" + clean(c.personality()), smallFont));
                doc.add(new Paragraph("    背景：" + clean(c.background()), smallFont));
                doc.add(new Paragraph("    秘密：" + clean(c.secretMission()), smallFont));
            }
            doc.add(new Paragraph(" ", bodyFont));

            // 真相
            doc.add(new Paragraph("二、案件真相", headingFont));
            doc.add(new Paragraph(clean(pkg.truth()), bodyFont));
            doc.add(new Paragraph(" ", bodyFont));

            // 时间线
            doc.add(new Paragraph("三、时间线", headingFont));
            for (TimelineEvent e : pkg.timeline()) {
                doc.add(new Paragraph("    [" + clean(e.time()) + "] " + clean(e.event())
                    + "（涉及：" + String.join("、", e.involved().stream().map(PdfExporter::clean).toList()) + "）", smallFont));
            }
            doc.add(new Paragraph(" ", bodyFont));

            // 线索卡
            doc.add(new Paragraph("四、线索卡", headingFont));
            for (ClueCard k : pkg.clueCards()) {
                doc.add(new Paragraph("    [" + clean(k.id()) + "]（第" + k.round() + "轮，" + clueTypeLabel(k.type())
                    + (k.isPublic() ? "，公开" : "，非公开") + "，地点：" + clean(k.location()) + "）", smallFont));
                doc.add(new Paragraph("        内容：" + clean(k.content()), bodyFont));
                doc.add(new Paragraph("        提示：" + clean(k.hint()), smallFont));
            }
            doc.add(new Paragraph(" ", bodyFont));

            // 个人剧本
            doc.add(new Paragraph("五、角色个人剧本", headingFont));
            for (Map.Entry<String, CharacterScript> e : pkg.characterScripts().entrySet()) {
                doc.add(new Paragraph("    ◆ " + clean(e.getKey()), bodyFont));
                doc.add(new Paragraph("        已知：" + clean(e.getValue().knownInfo()), smallFont));
                doc.add(new Paragraph("        秘密：" + clean(e.getValue().secret()), smallFont));
                doc.add(new Paragraph("        剧本正文：" + clean(e.getValue().scriptText()), bodyFont));
            }
            doc.add(new Paragraph(" ", bodyFont));

            // 主持人手册
            doc.add(new Paragraph("六、主持人手册", headingFont));
            if (pkg.hostManual() != null) {
                for (GamePhase p : pkg.hostManual().gameFlow()) {
                    doc.add(new Paragraph("    [" + clean(p.phase()) + "，" + clean(p.duration()) + "] " + clean(p.instructions()), smallFont));
                }
                doc.add(new Paragraph("    投票指引：" + clean(pkg.hostManual().votingGuide()), bodyFont));
            }

            // 结局
            doc.add(new Paragraph("七、结局分支", headingFont));
            for (Ending en : pkg.endings()) {
                doc.add(new Paragraph("    ◆ " + clean(en.condition()), bodyFont));
                doc.add(new Paragraph("        " + clean(en.narrative()), smallFont));
            }

            doc.close();
            log.info("PDF 导出完成，大小 {} 字节", bos.size());
            return bos.toByteArray();
        } catch (Exception e) {
            log.error("PDF 导出失败", e);
            return ("PDF 导出失败: " + e.getMessage()).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static String clueTypeLabel(ClueType type) {
        return switch (type) {
            case PHYSICAL -> "物证";
            case WITNESS -> "人证";
        };
    }

    private static String difficultyLabel(DifficultyLevel level) {
        return switch (level) {
            case NOVICE -> "新手";
            case INTERMEDIATE -> "进阶";
            case HARDCORE -> "硬核";
        };
    }

    private static String modeLabel(GenerationMode mode) {
        return switch (mode) {
            case LLM_ONLY -> "纯大模型";
            case LLM_SMALL_COOP -> "大模型+小模型协同";
        };
    }

    /**
     * 文本清洗：去除大模型可能混入的 Markdown / HTML / LaTeX 标记符号，
     * 并折叠因删除标记产生的多余空行。null 或空白统一返回空串。
     */
    private static String clean(String s) {
        if (s == null || s.isBlank()) {
            return "";
        }
        String t = s;
        // 1. HTML / Markdown 标签：<b>、</b>、<font ...> 等
        t = t.replaceAll("<[^>]*>", "");
        // 2. LaTeX 数学定界符：$$、\[ \]、\( \)
        t = t.replace("$$", "").replace("\\[", "").replace("\\]", "")
             .replace("\\(", "").replace("\\)", "");
        // 3. Markdown 强调 / 标题 / 行内代码标记
        t = t.replace("**", "").replace("__", "").replace("`", "")
             .replace("#", "").replace("*", "").replace("_", "");
        // 4. 残留的尖括号
        t = t.replace("<", "").replace(">", "");
        // 5. 折叠删除标记后产生的多余空行 / 行首行尾空白
        t = t.replaceAll("[ \\t]*\\n[ \\t]*\\n+", "\n").trim();
        return t;
    }
}
