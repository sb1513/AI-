package com.murder.designer.llm;

import com.murder.designer.model.*;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.StringJoiner;

/**
 * 提示词工厂：集中构造各生成阶段与修复阶段的提示词。
 * <p>
 * 所有提示词要求大模型以 JSON 结构化输出，JSON schema 在提示词中显式声明，
 * 客户端侧通过 {@code response_format=json_object} 约束输出。
 * </p>
 */
@Component
public class PromptFactory {

    private static final String SYSTEM_PROMPT = """
        你是一位资深剧本杀编剧与推理逻辑专家，擅长人物塑造、悬疑叙事与严密的时间线/证据链设计。
        你的任务是根据用户需求生成完整、可玩、逻辑自洽的中文剧本杀内容。
        写作规范：
        1. 内容必须积极健康、合法合规，严禁血腥暴力、色情低俗、恐怖惊悚的细节描写。
        2. "恐怖程度"仅控制悬疑氛围与心理张力的强弱，不出现任何不当内容。
        3. 人物动机必须合理、时间线必须自洽、线索必须能形成闭环。
        4. 所有输出严格遵循下方指定的 JSON 结构，只输出 JSON，不输出任何解释或 markdown 代码块。
        """;

    private final ObjectMapper objectMapper;

    public PromptFactory(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 构造角色生成提示词。
     */
    public List<ChatMessage> characters(GenerateRequest req) {
        String user = String.format("""
            请为一局剧本杀设计 %d 名角色（其中 1 名受害者、1 名凶手、其余为嫌疑人）。
            题材：%s
            时代背景：%s
            恐怖程度：%d（0-5，仅影响悬疑氛围）
            额外要求：%s

            请按如下 JSON 结构输出（relations.target 使用角色姓名；roleType 取值 NORMAL/VICTIM/MURDERER）：
            {"characters": [
              {"id":"C1","name":"张三","age":30,"gender":"男","occupation":"...",
               "appearance":"外貌描述","personality":"性格","background":"背景故事",
               "secretMission":"秘密任务/隐藏动机",
               "relations":[{"target":"李四","relation":"仇人","detail":"具体关系"}],
               "roleType":"NORMAL"}
            ]}
            """,
            req.playerCount(),
            req.theme(),
            req.era(),
            req.horrorLevel(),
            req.extraRequirements() == null ? "无" : req.extraRequirements());
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造真相生成提示词。
     */
    public List<ChatMessage> truth(GenerateRequest req, String charactersSummary) {
        String user = String.format("""
            根据以下角色信息与需求，写出本案的完整"真相"（凶手、作案动机、作案手法、精确时间线、关键证据链如何锁定凶手）。
            题材：%s，恐怖程度：%d，额外要求：%s

            角色信息：
            %s

            请按如下 JSON 结构输出：
            {"truth": "完整的真相叙述"}
            """,
            req.theme(), req.horrorLevel(),
            req.extraRequirements() == null ? "无" : req.extraRequirements(),
            charactersSummary);
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造时间线生成提示词。
     */
    public List<ChatMessage> timeline(GenerateRequest req, String charactersSummary, String truth) {
        String user = String.format("""
            根据角色与真相，生成案发前后完整、按时间排序、无矛盾的时间线。
            角色信息：
            %s

            真相：
            %s

            请按如下 JSON 结构输出（time 使用 HH:mm 或"案发前X小时"等可比较格式，involved 使用角色姓名）：
            {"timeline": [
              {"time":"20:00","event":"事件描述","involved":["张三","李四"]}
            ]}
            """, charactersSummary, truth);
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造线索卡生成提示词。
     */
    public List<ChatMessage> clues(GenerateRequest req, String charactersSummary, String timelineSummary, String truth) {
        String user = String.format("""
            根据角色、时间线与真相，设计一整套线索卡（建议 12~18 张，分为 3 轮），确保每条线索都能指向真相、形成闭环。
            角色信息：
            %s

            时间线：
            %s

            真相：
            %s

            请按如下 JSON 结构输出（type 取值 PHYSICAL/WITNESS，relatedCharacter 使用角色姓名）：
            {"clueCards": [
              {"id":"K1","round":1,"type":"PHYSICAL","location":"书房",
               "content":"线索内容","isPublic":true,"relatedCharacter":"张三","hint":"调查提示"}
            ]}
            """, charactersSummary, timelineSummary, truth);
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造角色个人剧本生成提示词。
     */
    public List<ChatMessage> scripts(GenerateRequest req, String charactersSummary, String timelineSummary, String truth) {
        String user = String.format("""
            为每位角色编写个人剧本（仅本人可见的部分），包括已知信息、隐藏秘密、任务目标、建议台词与完整剧本正文。
            角色信息：
            %s

            时间线：
            %s

            真相：
            %s

            请按如下 JSON 结构输出（键为角色姓名）：
            {"scripts": {
              "张三": {"knownInfo":"已知信息","secret":"隐藏秘密",
                       "objectives":["目标1","目标2"],
                       "suggestedLines":["台词1"],
                       "scriptText":"完整剧本正文"}
            }}
            """, charactersSummary, timelineSummary, truth);
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造结局生成提示词。
     */
    public List<ChatMessage> endings(GenerateRequest req, String truth) {
        String user = String.format("""
            根据真相，设计 3~4 个结局分支（例如：凶手被投出/凶手逃脱/关键线索未发现等），每个结局有触发条件与叙事文本。
            真相：
            %s

            请按如下 JSON 结构输出：
            {"endings": [
              {"condition":"触发条件","narrative":"结局叙事"}
            ]}
            """, truth);
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造主持人手册生成提示词。
     */
    public List<ChatMessage> hostManual(GenerateRequest req, String timelineSummary, String truth) {
        String user = String.format("""
            编写一份主持人手册，包含完整游戏流程（分阶段）、关键时刻提示、备用提示（玩家卡关时使用）与投票指引。
            时间线：
            %s

            真相：
            %s

            请按如下 JSON 结构输出：
            {"hostManual": {
              "gameFlow":[{"phase":"阶段名","duration":"时长","instructions":"主持指引"}],
              "keyMoments":["关键时刻1"],
              "backupHints":["备用提示1"],
              "votingGuide":"投票指引文本"
            }}
            """, timelineSummary, truth);
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造角色修复提示词：携带当前有问题的角色 JSON + 检测到的问题，要求针对性修复。
     */
    public List<ChatMessage> repairCharacters(GenerateRequest req, List<GameCharacter> currentCharacters,
                                              List<LogicIssue> issues) {
        String user = String.format("""
            以下是你之前生成的角色数据，但小模型逻辑检测发现了问题。请根据问题描述修复角色设定，
            解决动机不一致、关系不完整等问题，然后重新输出完整的角色 JSON。

            题材：%s，时代背景：%s，恐怖程度：%d

            ── 当前角色数据 ──
            %s

            ── 检测到的逻辑问题 ──
            %s

            请修复后按此 JSON 结构输出（relations.target 使用角色姓名；roleType 取值 NORMAL/VICTIM/MURDERER）：
            {"characters": [
              {"id":"C1","name":"张三","age":30,"gender":"男","occupation":"...",
               "appearance":"外貌描述","personality":"性格","background":"背景故事",
               "secretMission":"秘密任务/隐藏动机",
               "relations":[{"target":"李四","relation":"仇人","detail":"具体关系"}],
               "roleType":"NORMAL"}
            ]}
            """,
            req.theme(), req.era(), req.horrorLevel(),
            toJson(currentCharacters), formatIssues(issues));
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造时间线修复提示词。
     */
    public List<ChatMessage> repairTimeline(GenerateRequest req, String charactersSummary, String truth,
                                            List<TimelineEvent> currentTimeline, List<LogicIssue> issues) {
        String user = String.format("""
            以下是你之前生成的时间线数据，但小模型逻辑检测发现了时间线矛盾或动机冲突问题。
            请根据问题描述修复时间线，然后重新输出。

            角色信息：%s
            真相：%s

            ── 当前时间线数据 ──
            %s

            ── 检测到的逻辑问题 ──
            %s

            请修复后按此 JSON 结构输出（time 使用 HH:mm 或"案发前X小时"等可比较格式）：
            {"timeline": [{"time":"20:00","event":"事件描述","involved":["张三","李四"]}]}
            """,
            charactersSummary, truth, toJson(currentTimeline), formatIssues(issues));
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造线索卡修复提示词。
     */
    public List<ChatMessage> repairClues(GenerateRequest req, String charactersSummary, String timelineSummary,
                                         String truth, List<ClueCard> currentClues, List<LogicIssue> issues) {
        String user = String.format("""
            以下是你之前生成的线索卡数据，但小模型逻辑检测发现了孤立线索或线索冗余问题。
            请根据问题描述修复线索卡，确保每条线索都能指向真相、形成闭环，然后重新输出。

            角色信息：%s
            时间线：%s
            真相：%s

            ── 当前线索卡数据 ──
            %s

            ── 检测到的逻辑问题 ──
            %s

            请修复后按此 JSON 结构输出（type 取值 PHYSICAL/WITNESS）：
            {"clueCards": [
              {"id":"K1","round":1,"type":"PHYSICAL","location":"书房",
               "content":"线索内容","isPublic":true,"relatedCharacter":"张三","hint":"调查提示"}
            ]}
            """,
            charactersSummary, timelineSummary, truth, toJson(currentClues), formatIssues(issues));
        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    /**
     * 构造 AI 定向修改提示词：用户给出自然语言指令，AI 据此修改指定模块。
     *
     * @param req             原始请求（提供题材/时代等上下文）
     * @param module          模块名称
     * @param instruction     用户的修改指令
     * @param currentDataJson 当前模块的 JSON 数据
     * @param contextJson     其他模块的上下文 JSON（仅供参考，不可修改）
     */
    public List<ChatMessage> aiEditModule(GenerateRequest req, String module, String instruction,
                                           String currentDataJson, String contextJson) {
        String moduleDesc = switch (module) {
            case "characters" -> "角色列表";
            case "timeline" -> "时间线";
            case "clues" -> "线索卡";
            case "scripts" -> "角色个人剧本";
            case "endings" -> "结局分支";
            case "manual" -> "主持人手册";
            case "truth" -> "案件真相";
            default -> module;
        };

        String outputSchema = switch (module) {
            case "characters" -> """
                {"characters": [
                  {"id":"C1","name":"张三","age":30,"gender":"男","occupation":"...",
                   "appearance":"外貌描述","personality":"性格","background":"背景故事",
                   "secretMission":"秘密任务/隐藏动机",
                   "relations":[{"target":"李四","relation":"仇人","detail":"具体关系"}],
                   "roleType":"NORMAL"}
                ]}""";
            case "timeline" -> """
                {"timeline": [
                  {"time":"20:00","event":"事件描述","involved":["张三","李四"]}
                ]}""";
            case "clues" -> """
                {"clueCards": [
                  {"id":"K1","round":1,"type":"PHYSICAL","location":"书房",
                   "content":"线索内容","isPublic":true,"relatedCharacter":"张三","hint":"调查提示"}
                ]}""";
            case "scripts" -> """
                {"scripts": {
                  "张三": {"knownInfo":"已知信息","secret":"隐藏秘密",
                           "objectives":["目标1","目标2"],
                           "suggestedLines":["台词1"],
                           "scriptText":"完整剧本正文"}
                }}""";
            case "endings" -> """
                {"endings": [
                  {"condition":"触发条件","narrative":"结局叙事"}
                ]}""";
            case "manual" -> """
                {"hostManual": {
                  "gameFlow":[{"phase":"阶段名","duration":"时长","instructions":"主持指引"}],
                  "keyMoments":["关键时刻1"],
                  "backupHints":["备用提示1"],
                  "votingGuide":"投票指引文本"
                }}""";
            case "truth" -> """
                {"truth": "完整的真相叙述"}""";
            default -> "{}";
        };

        String user = String.format("""
            用户要求对剧本中的「%s」模块进行以下修改：

            【修改指令】
            %s

            【当前该模块的数据】
            %s

            【其他模块上下文（仅供参考，不要修改）】
            %s

            请根据用户的修改指令，对该模块进行修改。保持未被提及的部分不变，只输出修改后的完整 JSON。
            注意：修改后的内容必须与剧本其他部分保持逻辑一致。

            请按如下 JSON 结构输出：
            %s
            """, moduleDesc, instruction, currentDataJson, contextJson, outputSchema);

        return List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(user));
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(obj);
        } catch (Exception e) {
            return String.valueOf(obj);
        }
    }

    private String formatIssues(List<LogicIssue> issues) {
        StringJoiner sj = new StringJoiner("\n");
        for (LogicIssue i : issues) {
            sj.add("- [" + i.severity() + "][" + i.type() + "] 位置：" + i.location()
                + " 问题：" + i.description() + " 建议：" + i.suggestion());
        }
        return sj.toString();
    }
}
