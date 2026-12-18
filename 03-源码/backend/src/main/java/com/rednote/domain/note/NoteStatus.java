package com.rednote.domain.note;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 笔记 7 状态生命周期显式状态机（含审核员存疑上报管理员终审 ESCALATED，零框架依赖）
 */
public enum NoteStatus {
    DRAFT,
    PENDING_REVIEW,
    ESCALATED,
    PUBLISHED,
    REJECTED,
    APPEALING,
    TAKEDOWN;

    private static final Map<NoteStatus, Set<NoteStatus>> TRANSITIONS = new EnumMap<>(NoteStatus.class);

    static {
        TRANSITIONS.put(DRAFT, EnumSet.of(PENDING_REVIEW, REJECTED));
        TRANSITIONS.put(PENDING_REVIEW, EnumSet.of(PUBLISHED, REJECTED, ESCALATED));
        TRANSITIONS.put(ESCALATED, EnumSet.of(PUBLISHED, REJECTED));
        TRANSITIONS.put(PUBLISHED, EnumSet.of(TAKEDOWN, PENDING_REVIEW));
        TRANSITIONS.put(REJECTED, EnumSet.of(APPEALING, DRAFT));
        TRANSITIONS.put(APPEALING, EnumSet.of(PUBLISHED, REJECTED, ESCALATED));
        TRANSITIONS.put(TAKEDOWN, EnumSet.of(APPEALING));
    }

    public boolean canTransitionTo(NoteStatus target) {
        Set<NoteStatus> allowed = TRANSITIONS.get(this);
        return allowed != null && allowed.contains(target);
    }

    public Set<NoteStatus> allowedTargets() {
        return EnumSet.copyOf(TRANSITIONS.getOrDefault(this, EnumSet.noneOf(NoteStatus.class)));
    }
}
