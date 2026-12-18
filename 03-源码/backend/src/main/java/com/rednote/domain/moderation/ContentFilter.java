package com.rednote.domain.moderation;

import java.util.List;
import java.util.Optional;

/**
 * 内容风控过滤器策略接口（责任链模式，零框架依赖）
 */
public interface ContentFilter {
    /**
     * 校验标题与正文，若违规返回拦截原因，合法返回 Optional.empty()
     */
    Optional<String> check(String title, String content);

    /**
     * 敏感词默认策略实现
     */
    class SensitiveWordFilter implements ContentFilter {
        private static final List<String> DEFAULT_BANNED = List.of(
                "赌博", "诈骗", "刷单返现", "违禁品", "涉黄", "暴力恐怖", "非法集资"
        );

        @Override
        public Optional<String> check(String title, String content) {
            String combined = (title == null ? "" : title) + " " + (content == null ? "" : content);
            for (String word : DEFAULT_BANNED) {
                if (combined.contains(word)) {
                    return Optional.of("命中社区违禁敏感词：" + word);
                }
            }
            return Optional.empty();
        }
    }

    /**
     * 文本长度与灌水校验过滤器
     */
    class ContentLengthFilter implements ContentFilter {
        @Override
        public Optional<String> check(String title, String content) {
            if (title == null || title.trim().length() < 2 || title.trim().length() > 60) {
                return Optional.of("标题长度须在 2~60 个字符之间");
            }
            if (content == null || content.trim().length() < 5) {
                return Optional.of("正文内容过短，请补充更多有效分享信息");
            }
            return Optional.empty();
        }
    }

    /**
     * 责任链编排器
     */
    class Chain {
        private final List<ContentFilter> filters;

        public Chain(List<ContentFilter> filters) {
            this.filters = filters;
        }

        public static Chain defaultChain() {
            return new Chain(List.of(new ContentLengthFilter(), new SensitiveWordFilter()));
        }

        public Optional<String> execute(String title, String content) {
            for (ContentFilter filter : filters) {
                Optional<String> violation = filter.check(title, content);
                if (violation.isPresent()) {
                    return violation;
                }
            }
            return Optional.empty();
        }
    }
}
