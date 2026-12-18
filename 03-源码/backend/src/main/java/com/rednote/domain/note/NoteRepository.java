package com.rednote.domain.note;

import com.rednote.common.PageResult;

import java.util.List;
import java.util.Optional;

public interface NoteRepository {
    Optional<Note> findById(Long id);
    Note save(Note note);
    boolean updateWithOptimisticLock(Note note);
    void deleteById(Long id);

    PageResult<Note> findPublishedFeed(String channel, String keyword, Long topicId, int page, int size);
    PageResult<Note> findPublishedByAuthorIds(List<Long> authorIds, int page, int size);
    PageResult<Note> findByAuthor(Long authorId, NoteStatus status, int page, int size);
    PageResult<Note> findByStatuses(List<NoteStatus> statuses, int page, int size);

    void incrementViewCount(Long noteId);
    void adjustLikeCount(Long noteId, int delta);
    void adjustFavoriteCount(Long noteId, int delta);
    void adjustCommentCount(Long noteId, int delta);
    List<Note> findTopByAuthor(Long authorId, int limit);
    long countByAuthor(Long authorId);
    List<Note> findPublishedByIds(List<Long> ids);
    long countByStatus(NoteStatus status);
    long countAll();

    void bindTopics(Long noteId, List<Long> topicIds);
    List<Topic> findTopicsByNoteId(Long noteId);
    List<Topic> findHotTopics(int limit);
    Topic findOrCreateTopic(String name);
}
