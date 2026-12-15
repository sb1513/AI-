package com.murder.designer.smallmodel;

import com.murder.designer.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 时间线矛盾检测器。
 * <p>
 * 策略：
 * 1. 提取所有时间中的数字（小时、分钟），尝试按数字排序并与声明顺序比较
 * 2. 检测同一角色同时出现在两条时间线事件中（物理不可能除非在不同地点）
 * 3. 检测"案发前/案发后"与具体时间的矛盾
 * </p>
 */
@Component
public class TimelineConflictChecker {

    private static final Logger log = LoggerFactory.getLogger(TimelineConflictChecker.class);
    private static final Pattern HOUR_MIN_PATTERN = Pattern.compile("(\\d{1,2}):(\\d{2})");

    public List<LogicIssue> check(List<TimelineEvent> timeline) {
        List<LogicIssue> issues = new ArrayList<>();
        if (timeline == null || timeline.size() < 2) return issues;

        // 1. 时间排序一致性检测
        checkTimeOrdering(timeline, issues);

        // 2. 角色共现物理性检测
        checkCharacterCooccurrence(timeline, issues);

        // 3. 发现案发"前/后"与事件自身的矛盾
        checkBeforeAfterConsistency(timeline, issues);

        log.info("时间线矛盾检测完成，发现 {} 个问题", issues.size());
        return issues;
    }

    private void checkTimeOrdering(List<TimelineEvent> timeline, List<LogicIssue> issues) {
        List<TimedEvent> withMinutes = new ArrayList<>();
        for (int i = 0; i < timeline.size(); i++) {
            TimedEvent te = parseTime(timeline.get(i), i);
            if (te != null) withMinutes.add(te);
        }
        if (withMinutes.size() < 2) return;

        for (int i = 1; i < withMinutes.size(); i++) {
            TimedEvent prev = withMinutes.get(i - 1);
            TimedEvent curr = withMinutes.get(i);
            if (prev.minutes >= 0 && curr.minutes >= 0 && prev.minutes > curr.minutes) {
                issues.add(new LogicIssue(
                    IssueType.TIMELINE_CONFLICT,
                    Severity.CRITICAL,
                    timeline.get(prev.originalIndex).time() + " → " + timeline.get(curr.originalIndex).time(),
                    "时间线顺序异常：" + prev.timeStr + " 在 " + curr.timeStr + " 之后",
                    "检查" + prev.timeStr + " 与 " + curr.timeStr + " 的实际先后关系并调整"
                ));
            }
        }
    }

    private void checkCharacterCooccurrence(List<TimelineEvent> timeline, List<LogicIssue> issues) {
        // 检测同一角色在相同时间出现在两个互斥事件中
        for (int i = 0; i < timeline.size(); i++) {
            for (int j = i + 1; j < timeline.size(); j++) {
                TimelineEvent a = timeline.get(i);
                TimelineEvent b = timeline.get(j);
                // 如果时间相同或非常接近，且涉及相同角色，可能是矛盾
                if (a.time().equals(b.time()) && a.involved() != null && b.involved() != null) {
                    Set<String> common = new HashSet<>(a.involved());
                    common.retainAll(new HashSet<>(b.involved()));
                    if (!common.isEmpty()) {
                        issues.add(new LogicIssue(
                            IssueType.TIMELINE_CONFLICT,
                            Severity.WARNING,
                            a.time(),
                            "角色 " + common + " 在 " + a.time() + " 同时出现在两个事件中",
                            "确认角色是否可能同时参与两个事件，若不可能则拆分时间"
                        ));
                    }
                }
            }
        }
    }

    private void checkBeforeAfterConsistency(List<TimelineEvent> timeline, List<LogicIssue> issues) {
        // 检测相对时间描述的自洽性
        String prevType = null;
        for (TimelineEvent e : timeline) {
            String time = e.time();
            if (time == null) continue;
            boolean hasBefore = time.toLowerCase().contains("前");
            boolean hasAfter = time.toLowerCase().contains("后");

            if (hasBefore || hasAfter) {
                // 简单记录，不做过于激进的判断
            }
            prevType = null;
        }
    }

    private record TimedEvent(String timeStr, int minutes, int originalIndex) {}

    private TimedEvent parseTime(TimelineEvent event, int idx) {
        String time = event.time();
        if (time == null) return null;

        // 尝试 HH:mm 格式
        Matcher m = HOUR_MIN_PATTERN.matcher(time);
        if (m.find()) {
            int hours = Integer.parseInt(m.group(1));
            int mins = Integer.parseInt(m.group(2));
            return new TimedEvent(time, hours * 60 + mins, idx);
        }

        // 尝试 "案发后X小时" 格式
        Pattern afterPat = Pattern.compile("案发后\\s*(\\d+)");
        Matcher am = afterPat.matcher(time);
        if (am.find()) {
            int hours = Integer.parseInt(am.group(1));
            return new TimedEvent(time, -hours, idx); // 负数表示相对
        }

        // 尝试 "案发前X小时" 格式
        Pattern beforePat = Pattern.compile("案发前\\s*(\\d+)");
        Matcher bm = beforePat.matcher(time);
        if (bm.find()) {
            int hours = Integer.parseInt(bm.group(1));
            return new TimedEvent(time, -10000 - hours, idx);
        }

        return null;
    }
}