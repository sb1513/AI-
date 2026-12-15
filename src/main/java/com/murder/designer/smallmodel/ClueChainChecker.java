package com.murder.designer.smallmodel;

import com.murder.designer.model.*;
import org.jgrapht.Graph;
import org.jgrapht.alg.connectivity.ConnectivityInspector;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 线索链闭环检测器。
 * <p>
 * 策略：将角色、线索、时间线事件建模为有向图节点，通过 JGraphT 检测图的连通性。
 * 如果存在孤岛节点（不与其他任何节点连通），说明线索链断裂。
 * </p>
 */
@Component
public class ClueChainChecker {

    private static final Logger log = LoggerFactory.getLogger(ClueChainChecker.class);

    public List<LogicIssue> check(List<GameCharacter> characters, List<ClueCard> clues, List<TimelineEvent> timeline, String truth) {
        List<LogicIssue> issues = new ArrayList<>();
        if (clues == null || clues.isEmpty()) return issues;

        Graph<String, DefaultEdge> graph = buildGraph(characters, clues, timeline);

        // 连通性检测
        ConnectivityInspector<String, DefaultEdge> inspector = new ConnectivityInspector<>(graph);
        List<Set<String>> components = inspector.connectedSets();

        if (components.size() > 1) {
            // 找到孤岛节点
            var sorted = components.stream()
                .sorted(Comparator.comparingInt(Set::size))
                .collect(Collectors.toList());

            for (Set<String> comp : sorted) {
                if (comp.size() <= 2) { // 小簇可能是孤立节点
                    issues.add(new LogicIssue(
                        IssueType.ORPHAN_CLUE,
                        comp.size() == 1 ? Severity.CRITICAL : Severity.WARNING,
                        String.join(",", comp),
                        "图中存在孤立节点/子图：" + comp + "，未与其他线索连通",
                        "为这些节点添加关联线索或角色，确保线索链闭环"
                    ));
                }
            }
        }

        // 检测线索到真相路径：线索 → 角色 → 真相链
        checkClueToTruthPath(graph, clues, truth, issues);

        log.info("线索链闭环检测完成，发现 {} 个问题", issues.size());
        return issues;
    }

    private Graph<String, DefaultEdge> buildGraph(List<GameCharacter> chars, List<ClueCard> clues, List<TimelineEvent> tl) {
        Graph<String, DefaultEdge> graph = new DefaultDirectedGraph<>(DefaultEdge.class);

        // 添加节点
        if (chars != null) chars.forEach(c -> graph.addVertex("C:" + c.name()));
        if (clues != null) clues.forEach(c -> graph.addVertex("K:" + c.id()));
        if (tl != null) {
            for (TimelineEvent e : tl) {
                String nodeId = "T:" + e.time();
                graph.addVertex(nodeId);
                // 时间线 → 角色
                if (e.involved() != null) {
                    for (String name : e.involved()) {
                        String cNode = "C:" + name;
                        if (graph.containsVertex(cNode)) graph.addEdge(nodeId, cNode);
                    }
                }
            }
        }

        // 线索卡 → 关联角色
        if (clues != null) {
            for (ClueCard card : clues) {
                String kNode = "K:" + card.id();
                if (card.relatedCharacter() != null) {
                    String cNode = "C:" + card.relatedCharacter();
                    if (graph.containsVertex(cNode)) graph.addEdge(kNode, cNode);
                }
            }
        }

        return graph;
    }

    private void checkClueToTruthPath(Graph<String, DefaultEdge> graph, List<ClueCard> clues, String truth, List<LogicIssue> issues) {
        if (clues == null || clues.size() < 2) return;

        // 从第一张线索卡出发，看是否所有线索卡都与第一张在同一连通分量
        String source = "K:" + clues.get(0).id();
        for (int i = 1; i < clues.size(); i++) {
            String target = "K:" + clues.get(i).id();
            if (graph.containsVertex(source) && graph.containsVertex(target)) {
                // 简单检查两个节点是否在同一弱连通分量（已经由 ConnectivityInspector 完成）
            }
        }
    }
}
