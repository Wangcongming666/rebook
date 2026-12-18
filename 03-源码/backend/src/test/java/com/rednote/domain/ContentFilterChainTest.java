package com.rednote.domain;

import com.rednote.domain.moderation.ContentFilter;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ContentFilterChainTest {

    private final ContentFilter.Chain chain = ContentFilter.Chain.defaultChain();

    @Test
    void shouldPassCleanContent() {
        Optional<String> res = chain.execute("周末城市徒步攻略", "今天走完了 15 公里山林步道，风景绝美强烈推荐！");
        assertTrue(res.isEmpty());
    }

    @Test
    void shouldBlockSensitiveWords() {
        Optional<String> res = chain.execute("兼职高薪日结", "加好友参与刷单返现活动日入过千");
        assertTrue(res.isPresent());
        assertTrue(res.get().contains("刷单返现"));
    }

    @Test
    void shouldBlockTooShortTitle() {
        Optional<String> res = chain.execute("a", "正文内容足够长用于测试标题校验");
        assertTrue(res.isPresent());
        assertTrue(res.get().contains("标题长度"));
    }
}
