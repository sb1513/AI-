package com.murder.designer.model;

/**
 * 逻辑问题类型。
 */
public enum IssueType {
    /** 时间线矛盾 */
    TIMELINE_CONFLICT,
    /** 人物动机不一致 */
    MOTIVE_INCONSISTENT,
    /** 孤立线索（无法闭环） */
    ORPHAN_CLUE,
    /** 冗余线索 */
    REDUNDANT_CLUE,
    /** 人物关系不完整 */
    RELATION_INCOMPLETE
}
