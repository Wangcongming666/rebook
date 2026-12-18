<template>
  <div class="creator-platform">
    <!-- 顶部导航栏（仿 creator.xiaohongshu.com） -->
    <header class="cp-header">
      <div class="cp-header-left" @click="activeSection = 'home'">
        <span class="cp-logo-pill">小红书</span>
        <span class="cp-brand-title">创作服务平台</span>
      </div>

      <div class="cp-header-right">
        <button class="cp-back-home" @click="router.push('/')">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M15 18l-6-6 6-6" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          <span>返回社区</span>
        </button>

        <el-dropdown trigger="click">
          <button class="cp-user-trigger">
            <img
              v-if="auth.user?.avatarUrl"
              :src="auth.user.avatarUrl"
              class="cp-user-avatar"
              alt="avatar"
            />
            <span v-else class="cp-user-avatar cp-avatar-fallback">
              {{ (auth.user?.nickname || '我').slice(0, 1) }}
            </span>
            <span class="cp-user-name">{{ auth.user?.nickname || '创作者' }}</span>
            <svg class="cp-chevron" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M6 9l6 6 6-6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="router.push('/')">返回小红书首页</el-dropdown-item>
              <el-dropdown-item @click="router.push('/profile')">我的个人主页</el-dropdown-item>
              <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <div class="cp-body">
      <!-- 左侧创作服务侧边栏 -->
      <aside class="cp-sidebar" :class="{ collapsed: sidebarCollapsed }">
        <div class="cp-publish-wrap">
          <el-dropdown trigger="click" style="width: 100%" @command="handlePublishCommand">
            <button class="cp-publish-cta" :title="sidebarCollapsed ? '发布笔记' : ''">
              <svg class="cp-cta-plus" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <rect x="3.5" y="3.5" width="17" height="17" rx="4.5" />
                <path d="M12 8v8M8 12h8" stroke-linecap="round" />
              </svg>
              <span v-if="!sidebarCollapsed" class="cp-cta-text">发布笔记</span>
              <svg v-if="!sidebarCollapsed" class="cp-cta-arrow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M6 9l6 6 6-6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="image">发布图文笔记</el-dropdown-item>
                <el-dropdown-item command="video">发布视频笔记</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>

        <nav class="cp-nav">
          <button
            class="cp-nav-item"
            :class="{ active: activeSection === 'home' }"
            @click="activeSection = 'home'"
          >
            <svg class="cp-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5.5v-6h-5v6H4a1 1 0 0 1-1-1v-9.5z" stroke-linejoin="round" />
            </svg>
            <span v-if="!sidebarCollapsed">首页</span>
          </button>

          <button
            class="cp-nav-item"
            :class="{ active: activeSection === 'notes' }"
            @click="activeSection = 'notes'"
          >
            <svg class="cp-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <rect x="4" y="4" width="16" height="16" rx="3" />
              <path d="M8 9h8M8 13h8M8 17h5" stroke-linecap="round" />
            </svg>
            <span v-if="!sidebarCollapsed">笔记管理</span>
          </button>

          <button class="cp-nav-item" @click="toggleBuilderHub">
            <svg class="cp-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <rect x="3.5" y="4.5" width="17" height="15" rx="3" />
              <path d="M9 10l-2 2 2 2M15 10l2 2-2 2M13 9l-2 6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <span v-if="!sidebarCollapsed" class="cp-nav-label">Builder hub</span>
            <svg
              v-if="!sidebarCollapsed"
              class="cp-sub-chev"
              :class="{ open: builderOpen }"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="1.8"
            >
              <path d="M6 9l6 6 6-6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
          <div v-if="builderOpen && !sidebarCollapsed" class="cp-sub-nav">
            <button
              class="cp-sub-item"
              :class="{ active: activeSection === 'tools' }"
              @click="activeSection = 'tools'"
            >
              小工具
            </button>
            <button
              class="cp-sub-item"
              :class="{ active: activeSection === 'skills' }"
              @click="activeSection = 'skills'"
            >
              Red Skill
            </button>
          </div>

          <button
            class="cp-nav-item"
            :class="{ active: activeSection === 'analytics' }"
            @click="openAnalyticsSection"
          >
            <svg class="cp-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <rect x="3.5" y="4.5" width="17" height="15" rx="3" />
              <path d="M7.5 14l3-3 2.5 2 3.5-4" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <span v-if="!sidebarCollapsed" class="cp-nav-label">数据看板</span>
            <svg
              v-if="!sidebarCollapsed"
              class="cp-sub-chev"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="1.8"
            >
              <path d="M6 9l6 6 6-6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>

          <button
            class="cp-nav-item"
            :class="{ active: activeSection === 'activities' }"
            @click="activeSection = 'activities'"
          >
            <svg class="cp-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M5 4v16M5 5h11l-2 4 2 4H5" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <span v-if="!sidebarCollapsed">活动中心</span>
          </button>

          <button
            class="cp-nav-item"
            :class="{ active: activeSection === 'inspiration' }"
            @click="activeSection = 'inspiration'"
          >
            <svg class="cp-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M9 18h6M10 21h4M12 3a6 6 0 0 0-3.5 10.9c.7.5 1 1.2 1 2.1h5c0-.9.3-1.6 1-2.1A6 6 0 0 0 12 3z" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <span v-if="!sidebarCollapsed">笔记灵感</span>
          </button>

          <button
            class="cp-nav-item"
            :class="{ active: activeSection === 'academy' }"
            @click="activeSection = 'academy'"
          >
            <svg class="cp-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M2 10l10-5 10 5-10 5-10-5z" stroke-linejoin="round" />
              <path d="M6 12v5c0 1.5 2.7 3 6 3s6-1.5 6-3v-5" stroke-linecap="round" />
            </svg>
            <span v-if="!sidebarCollapsed">创作学院</span>
          </button>

          <button
            class="cp-nav-item"
            :class="{ active: activeSection === 'wiki' }"
            @click="activeSection = 'wiki'"
          >
            <svg class="cp-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 0-3 3V4z" stroke-linejoin="round" />
              <path d="M9 9h6M9 13h6" stroke-linecap="round" />
            </svg>
            <span v-if="!sidebarCollapsed">创作百科</span>
          </button>
        </nav>

        <button class="cp-collapse-btn" @click="sidebarCollapsed = !sidebarCollapsed">
          <svg class="cp-nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M4 6h16M4 12h12M4 18h16" stroke-linecap="round" />
          </svg>
          <span v-if="!sidebarCollapsed">收起侧边栏</span>
        </button>
      </aside>

      <!-- 右侧主内容工作区 -->
      <main class="cp-main">
        <!-- ===================== 1. 创作首页（完全还原官网 Dashboard） ===================== -->
        <div v-if="activeSection === 'home'" class="cp-home-grid">
          <div class="cp-home-center">
            <!-- 顶部账号与成长权益卡片 -->
            <section class="cp-card cp-profile-card">
              <div class="cp-profile-left">
                <img
                  v-if="auth.user?.avatarUrl"
                  :src="auth.user.avatarUrl"
                  class="cp-profile-avatar"
                  alt="avatar"
                />
                <div v-else class="cp-profile-avatar cp-avatar-fallback">
                  {{ (auth.user?.nickname || '我').slice(0, 1) }}
                </div>
                <div class="cp-profile-meta">
                  <div class="cp-name-line">
                    <span class="cp-nickname">{{ auth.user?.nickname || '创作者' }}</span>
                    <span class="cp-status-pill">
                      <i class="cp-status-dot" />
                      账号状态正常
                    </span>
                  </div>
                  <div class="cp-counts-line">
                    <span><b>{{ auth.user?.followingCount ?? 0 }}</b> 关注数</span>
                    <span><b>{{ auth.user?.followerCount ?? 0 }}</b> 粉丝数</span>
                    <span><b>{{ totalLikesAndFavs }}</b> 获赞与收藏</span>
                  </div>
                  <div class="cp-bio-line">
                    小红书账号: {{ auth.user?.username || 'rednote_creator' }}
                    <span class="cp-bio-sep">&nbsp;&nbsp;</span>
                    {{ auth.user?.bio || '记录真实生活与灵感创作' }}
                  </div>
                </div>
              </div>

              <div class="cp-profile-divider" />

              <div class="cp-growth-box">
                <div class="cp-growth-content">
                  <div class="cp-growth-title">成长旅程起点，带着以下权益出发吧</div>
                  <div class="cp-growth-perks">
                    <span class="cp-perk">🛍️ 买手合作</span>
                    <span class="cp-perk">📋 作者任务</span>
                    <button class="cp-text-link" @click="activeSection = 'activities'">查看全部 &gt;</button>
                  </div>
                  <div class="cp-growth-progress-label">
                    粉丝 <b>{{ auth.user?.followerCount ?? 0 }}</b> / 500
                  </div>
                  <div class="cp-growth-track">
                    <div
                      class="cp-growth-fill"
                      :style="{ width: Math.min(100, Math.max(6, ((auth.user?.followerCount ?? 0) / 500) * 100)) + '%' }"
                    />
                  </div>
                </div>
                <!-- 可爱盆栽芽苗成长徽章 SVG -->
                <div class="cp-growth-mascot" aria-hidden="true">
                  <svg viewBox="0 0 64 64" width="58" height="58">
                    <circle cx="32" cy="30" r="24" fill="#eefcf5" />
                    <path d="M32 22c0-7 6-11 11-10-1 6-5 10-11 10z" fill="#34d399" />
                    <path d="M32 22c0-6-5-9-9-8 1 5 4 8 9 8z" fill="#10b981" />
                    <circle cx="32" cy="33" r="11" fill="#ffd9c4" />
                    <circle cx="28.5" cy="32" r="1.4" fill="#3b2f2f" />
                    <circle cx="35.5" cy="32" r="1.4" fill="#3b2f2f" />
                    <path d="M29.5 36c1.5 1.4 3.5 1.4 5 0" fill="none" stroke="#3b2f2f" stroke-width="1.4" stroke-linecap="round" />
                    <path d="M20 42h24l-3 12H23l-3-12z" fill="#f97316" />
                    <rect x="18" y="39" width="28" height="4" rx="2" fill="#fb923c" />
                  </svg>
                </div>
              </div>
            </section>

            <!-- 新的创作（三卡片快捷入口） -->
            <section class="cp-card">
              <div class="cp-card-title">新的创作</div>
              <div class="cp-create-grid">
                <button class="cp-create-tile tile-image" @click="openComposer('image')">
                  <div class="tile-icon icon-orange">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <rect x="4" y="4" width="16" height="16" rx="3" />
                      <path d="M8.5 15.5l2.5-2.5 2 2 3-3.5" stroke-linecap="round" stroke-linejoin="round" />
                      <circle cx="9" cy="9" r="1.2" fill="currentColor" stroke="none" />
                    </svg>
                  </div>
                  <div class="tile-copy">
                    <div class="tile-title">发布图文笔记</div>
                    <div class="tile-desc">支持图片格式 png、jpg、jpeg</div>
                  </div>
                </button>

                <button class="cp-create-tile tile-video" @click="openComposer('video')">
                  <div class="tile-icon icon-blue">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <polygon points="9,7 18,12 9,17" fill="currentColor" stroke="none" />
                    </svg>
                  </div>
                  <div class="tile-copy">
                    <div class="tile-title">发布视频笔记</div>
                    <div class="tile-desc">支持视频格式 mp4、mov</div>
                  </div>
                </button>

                <button class="cp-create-tile tile-live" @click="liveDialogVisible = true">
                  <div class="tile-icon icon-pink">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <rect x="3.5" y="6.5" width="12.5" height="11" rx="2.5" />
                      <path d="M16 10l4.5-2.5v9L16 14v-4z" fill="currentColor" stroke="none" />
                    </svg>
                  </div>
                  <div class="tile-copy">
                    <div class="tile-title">去开播</div>
                    <div class="tile-desc">使用直播助手开播</div>
                  </div>
                </button>
              </div>
            </section>

            <!-- 笔记数据总览 / 直播数据总览 -->
            <section class="cp-card">
              <div class="cp-overview-head">
                <div class="cp-overview-tabs">
                  <button
                    class="cp-ov-tab"
                    :class="{ active: overviewTab === 'note' }"
                    @click="overviewTab = 'note'"
                  >
                    笔记数据总览
                    <span class="cp-info-badge" title="统计您发布笔记的曝光、互动与粉丝增长数据">i</span>
                  </button>
                  <button
                    class="cp-ov-tab"
                    :class="{ active: overviewTab === 'live' }"
                    @click="overviewTab = 'live'"
                  >
                    直播数据总览
                    <span class="cp-info-badge" title="统计开播场次与直播间互动数据">i</span>
                  </button>
                </div>
                <button class="cp-text-link" @click="openAnalyticsSection">查看详情 &gt;</button>
              </div>

              <div class="cp-overview-bar">
                <span class="cp-period-text">统计周期 {{ dateRangeLabel }}</span>
                <div class="cp-range-seg">
                  <button :class="{ active: statDays === 7 }" @click="switchDays(7)">近7日</button>
                  <button :class="{ active: statDays === 30 }" @click="switchDays(30)">近30日</button>
                </div>
              </div>

              <div v-if="overviewTab === 'note'" class="cp-metrics-groups">
                <div v-for="(group, gi) in metricGroups" :key="gi" class="cp-metric-group">
                  <div v-for="m in group" :key="m.label" class="cp-metric-cell">
                    <div class="cp-m-label">{{ m.label }}</div>
                    <div class="cp-m-value">{{ m.value }}</div>
                    <div class="cp-m-delta">
                      环比
                      <span :class="{ up: m.delta.startsWith('+') }">{{ m.delta }}</span>
                    </div>
                  </div>
                </div>
              </div>

              <div v-else class="cp-live-empty">
                <div class="cp-live-empty-title">近 {{ statDays }} 日暂无直播场次</div>
                <div class="cp-live-empty-desc">使用电脑直播助手开播后，将实时展示场观、互动率与新增粉丝数据</div>
                <el-button round type="danger" plain size="small" @click="liveDialogVisible = true">
                  立即去开播
                </el-button>
              </div>
            </section>

            <!-- 最新笔记 -->
            <section class="cp-card">
              <div class="cp-section-head">
                <div class="cp-card-title" style="margin-bottom: 0">最新笔记</div>
                <button class="cp-text-link" @click="activeSection = 'notes'">查看全部 &gt;</button>
              </div>

              <div v-if="myNotes.length === 0" class="cp-notes-empty">
                <span>还没有发布的笔记，点击上方「发布图文笔记」开始创作吧</span>
                <el-button type="danger" round size="small" @click="openComposer('image')">立即创作</el-button>
              </div>

              <div v-else class="cp-recent-list">
                <div v-for="n in myNotes.slice(0, 4)" :key="n.id" class="cp-recent-row">
                  <img :src="n.coverUrl" class="cp-recent-thumb" alt="cover" />
                  <div class="cp-recent-info">
                    <div class="cp-recent-title">{{ n.title }}</div>
                    <div class="cp-recent-sub">
                      <el-tag :type="statusTagType(n.status)" size="small" effect="light">{{ statusText(n.status) }}</el-tag>
                      <span>{{ n.channel }}</span>
                      <span>点赞 {{ n.likeCount || 0 }}</span>
                      <span>收藏 {{ n.favoriteCount || 0 }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </section>
          </div>

          <!-- 右侧栏：平台公告 + 热门活动 -->
          <aside class="cp-home-right">
            <section class="cp-card">
              <div class="cp-card-title">平台公告</div>
              <div class="cp-notice-banner" @click="showConvention">
                <div class="cp-notice-badge">R</div>
                <div>
                  <div class="cp-notice-title">社区公约</div>
                  <div class="cp-notice-sub">真诚分享，友好互动</div>
                </div>
              </div>
            </section>

            <section class="cp-card">
              <div class="cp-section-head">
                <div class="cp-card-title" style="margin-bottom: 0">热门活动</div>
                <span class="cp-muted-tip">官方活动，奖励多多</span>
              </div>

              <div class="cp-activity-list">
                <div
                  v-for="act in hotActivities"
                  :key="act.title"
                  class="cp-activity-item"
                  @click="joinActivity(act)"
                >
                  <div class="cp-act-cover" :style="{ background: act.bg }">
                    <span>{{ act.badge }}</span>
                  </div>
                  <div class="cp-act-meta">
                    <div class="cp-act-title">{{ act.title }}</div>
                    <div class="cp-act-date">{{ act.date }}</div>
                  </div>
                </div>
              </div>

              <button class="cp-more-activities" @click="activeSection = 'activities'">
                查看更多 &gt;
              </button>
            </section>
          </aside>
        </div>

        <!-- ===================== 2. 发布作品编辑器（图文 / 视频上传与发布） ===================== -->
        <div v-else-if="activeSection === 'compose'" class="cp-compose-wrap">
          <div class="cp-card cp-studio-card">
            <div class="studio-top">
              <div class="studio-top-left">
                <button class="studio-back-btn" @click="activeSection = 'home'">
                  ← 返回创作首页
                </button>
                <div class="studio-tabs">
                  <button class="s-tab" :class="{ active: postType === 'video' }" @click="postType = 'video'">
                    上传视频
                    <i class="s-bar" />
                  </button>
                  <button class="s-tab" :class="{ active: postType === 'image' }" @click="postType = 'image'">
                    上传图文
                    <i class="s-bar" />
                  </button>
                </div>
              </div>
              <button class="draft-pill" @click="activeSection = 'notes'">
                🗂️ 笔记管理 ({{ myNotes.length }})
              </button>
            </div>

            <div class="upload-zone">
              <el-upload
                v-if="postType === 'video'"
                drag
                :show-file-list="false"
                :http-request="uploadVideoToMinio"
                accept="video/mp4,video/webm"
                class="xhs-dragger"
              >
                <div class="cloud-icon">☁️</div>
                <div class="drop-tip">拖拽视频到此或点击上传（支持 MP4 / WebM，≤20MB）</div>
                <span class="red-upload-btn">上传视频</span>
              </el-upload>

              <el-upload
                v-else
                drag
                multiple
                :show-file-list="false"
                :http-request="uploadImageToMinio"
                accept="image/*"
                class="xhs-dragger"
              >
                <div class="cloud-icon">🖼️</div>
                <div class="drop-tip">拖拽多张图片到此或点击上传（支持 1~9 张，自动生成多图轮播）</div>
                <span class="red-upload-btn">上传图文</span>
              </el-upload>
            </div>

            <!-- 预置待上传测试素材栏（一键真实上传至 MinIO，便于直接演示） -->
            <div v-if="!editingNoteId" class="staged-media-box">
              <div class="staged-head">
                <div class="staged-title-wrap">
                  <span class="staged-badge">待上传素材</span>
                  <span class="staged-title">
                    {{ postType === 'video' ? '已预置本地测试视频（真实上传至 MinIO）' : `已预置 ${stagedImages.length} 张本地测试图片（真实上传至 MinIO）` }}
                  </span>
                </div>
                <div class="staged-actions">
                  <el-button
                    v-if="postType === 'video'"
                    size="small"
                    round
                    :loading="uploadingStaged"
                    type="danger"
                    @click="uploadStagedVideoToMinio"
                  >
                    {{ stagedVideo.uploadedUrl ? '重新上传至 MinIO' : '一键上传视频至 MinIO' }}
                  </el-button>
                  <el-button
                    v-else
                    size="small"
                    round
                    :loading="uploadingStaged"
                    :disabled="stagedImages.length === 0"
                    type="danger"
                    @click="uploadStagedImagesToMinio"
                  >
                    一键上传全部至 MinIO
                  </el-button>
                  <el-button size="small" round @click="resetComposerForm">清空重置</el-button>
                </div>
              </div>

              <div v-if="postType === 'image'" class="staged-img-list">
                <div v-for="(item, idx) in stagedImages" :key="item.name" class="staged-chip">
                  <img :src="item.url" class="staged-thumb" :alt="item.name" />
                  <div class="staged-meta">
                    <div class="staged-name">{{ item.name }}</div>
                    <div class="staged-sub">
                      <span>{{ item.sizeLabel }}</span>
                      <span class="staged-status" :class="{ done: item.uploaded }">
                        {{ item.uploaded ? '已上传 MinIO' : '待上传' }}
                      </span>
                    </div>
                  </div>
                  <button type="button" class="staged-del" title="移除" @click="stagedImages.splice(idx, 1)">✕</button>
                </div>
              </div>

              <div v-else class="staged-video-row">
                <div class="staged-chip active">
                  <img :src="stagedVideo.poster" class="staged-thumb" alt="poster" />
                  <div class="staged-meta">
                    <div class="staged-name">{{ stagedVideo.name }}</div>
                    <div class="staged-sub">
                      <span>{{ stagedVideo.sizeLabel }} · MP4</span>
                      <span class="staged-status" :class="{ done: Boolean(stagedVideo.uploadedUrl) }">
                        {{ stagedVideo.uploadedUrl ? '已上传 MinIO' : '待上传' }}
                      </span>
                    </div>
                  </div>
                </div>
                <el-radio-group v-model="selectedPresetVideoKey" size="small" @change="selectPresetVideo">
                  <el-radio-button value="ocean">海边日落 (1.7MB)</el-radio-button>
                  <el-radio-button value="flower">春日花园 (1.1MB)</el-radio-button>
                </el-radio-group>
              </div>
            </div>

            <div class="spec-strip">
              <div class="spec-col">
                <div class="spec-title">{{ postType === 'video' ? '视频大小' : '图片数量' }}</div>
                <div class="spec-desc">{{ postType === 'video' ? '支持上传最大 20MB 的高清短视频文件' : '单篇笔记支持 1~9 张高清图，首张自动作为封面' }}</div>
              </div>
              <div class="spec-col">
                <div class="spec-title">{{ postType === 'video' ? '视频格式' : '图片格式' }}</div>
                <div class="spec-desc">{{ postType === 'video' ? '支持常用视频格式，推荐使用 mp4、webm' : '支持 jpg、png、webp、gif，自动上传至 MinIO' }}</div>
              </div>
              <div class="spec-col">
                <div class="spec-title">合规审核</div>
                <div class="spec-desc">发布时自动经过敏感词责任链机审与审核员工作台流转</div>
              </div>
            </div>

            <div class="editor-section">
              <div class="demo-fill-bar">
                <span class="demo-fill-hint">支持直接上传本地文件或粘贴网络直链</span>
                <button type="button" class="demo-fill-btn" @click="fillDemoMedia">填充示例素材</button>
              </div>
              <template v-if="postType === 'image'">
                <div class="inline-add-row">
                  <el-input v-model="newImgUrl" placeholder="也可粘贴网络图片 URL 添加到轮播图..." @keyup.enter="addImageUrl" />
                  <el-button round @click="addImageUrl">添加图片</el-button>
                </div>
                <div v-if="imageList.length" class="img-grid">
                  <div v-for="(u, i) in imageList" :key="i" class="img-tile">
                    <img :src="u" alt="preview" />
                    <span v-if="i === 0" class="cover-tag">封面</span>
                    <button class="del-img" @click.prevent="imageList.splice(i, 1)">✕</button>
                  </div>
                </div>
              </template>

              <template v-else>
                <el-row :gutter="14" style="margin-bottom: 12px">
                  <el-col :span="12">
                    <el-input v-model="videoUrl" placeholder="视频直链 URL（.mp4）" />
                  </el-col>
                  <el-col :span="12">
                    <el-input v-model="videoPoster" placeholder="视频封面图 URL" />
                  </el-col>
                </el-row>
                <video v-if="videoUrl" :src="videoUrl" :poster="videoPoster" controls class="video-preview" />
              </template>

              <el-form label-position="top" style="margin-top: 18px">
                <el-form-item label="填写标题（会有更多赞哦）">
                  <el-input v-model="form.title" maxlength="60" show-word-limit placeholder="填写吸引人的标题（2~60 字）" />
                </el-form-item>
                <el-form-item label="正文内容">
                  <el-input v-model="form.content" type="textarea" :rows="5" placeholder="添加正文，分享你的真实经验、攻略或心情..." />
                </el-form-item>
                <el-row :gutter="16">
                  <el-col :span="12">
                    <el-form-item label="所属频道">
                      <el-select v-model="form.channel" style="width: 100%">
                        <el-option v-for="c in ['视频','旅行','穿搭','美食','科技','学习','生活']" :key="c" :label="c" :value="c" />
                      </el-select>
                    </el-form-item>
                  </el-col>
                  <el-col :span="12">
                    <el-form-item label="话题标签（逗号分隔）">
                      <el-input v-model="topicsText" placeholder="如：周末去哪儿, 咖啡探店" />
                    </el-form-item>
                  </el-col>
                </el-row>
                <div class="submit-row">
                  <el-button type="danger" round size="large" style="padding: 0 34px" @click="save(true)">
                    {{ editingNoteId ? '保存修改并提审' : '发布笔记' }}
                  </el-button>
                  <el-button round size="large" @click="save(false)">
                    {{ editingNoteId ? '仅保存修改' : '暂存草稿' }}
                  </el-button>
                  <el-button v-if="editingNoteId" round size="large" @click="cancelEdit">取消编辑</el-button>
                </div>
              </el-form>
            </div>
          </div>
        </div>

        <!-- ===================== 3. 笔记管理 ===================== -->
        <div v-else-if="activeSection === 'notes'" class="cp-card">
          <div class="cp-section-head" style="margin-bottom: 16px">
            <div class="cp-card-title" style="margin-bottom: 0">笔记管理</div>
            <el-button type="danger" round size="small" @click="openComposer('image')">+ 发布新笔记</el-button>
          </div>

          <div class="cp-filter-strip">
            <el-radio-group v-model="statusFilter" size="small" @change="loadMyNotes">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="PUBLISHED">已发布</el-radio-button>
              <el-radio-button value="PENDING_REVIEW">待审核</el-radio-button>
              <el-radio-button value="DRAFT">草稿</el-radio-button>
              <el-radio-button value="REJECTED">已驳回</el-radio-button>
              <el-radio-button value="APPEALING">申诉中</el-radio-button>
              <el-radio-button value="TAKEDOWN">已下架</el-radio-button>
            </el-radio-group>
          </div>

          <el-table :data="myNotes" style="width: 100%">
            <el-table-column label="笔记" min-width="260">
              <template #default="{ row }">
                <div class="cp-table-note">
                  <img :src="row.coverUrl" class="cp-table-thumb" alt="cover" />
                  <div>
                    <div class="cp-table-title">{{ row.title }}</div>
                    <div class="cp-table-sub">{{ row.channel }} · 点赞 {{ row.likeCount || 0 }} · 收藏 {{ row.favoriteCount || 0 }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="rejectReason" label="审核说明" min-width="160" />
            <el-table-column label="操作" width="220">
              <template #default="{ row }">
                <el-button size="small" link @click="startEditNote(row.id)">编辑</el-button>
                <el-button v-if="row.status === 'DRAFT'" size="small" type="primary" link @click="submitDraft(row.id)">提审</el-button>
                <el-button v-if="row.status === 'REJECTED' || row.status === 'TAKEDOWN'" size="small" type="warning" link @click="appealNote(row.id)">申诉</el-button>
                <el-button size="small" type="danger" link @click="removeNote(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- ===================== 4. 数据看板 ===================== -->
        <div v-else-if="activeSection === 'analytics'" class="cp-card">
          <div class="cp-section-head" style="margin-bottom: 16px">
            <div>
              <div class="cp-card-title" style="margin-bottom: 4px">创作数据看板</div>
              <div style="font-size: 12px; color: var(--xhs-muted)">
                展示您本人的近 {{ statDays }} 日曝光、点赞、收藏趋势及爆款笔记排行（预计算宽表 t_creator_daily_stat）
              </div>
            </div>
            <div class="cp-range-seg">
              <button :class="{ active: statDays === 7 }" @click="switchDays(7)">近7日</button>
              <button :class="{ active: statDays === 30 }" @click="switchDays(30)">近30日</button>
            </div>
          </div>

          <div class="cp-kpi-row">
            <div class="cp-kpi-box">
              <div class="cp-m-label">累计创作笔记</div>
              <div class="cp-m-value">{{ analyticsData.totalNotes }}</div>
            </div>
            <div class="cp-kpi-box">
              <div class="cp-m-label">近{{ statDays }}日总曝光</div>
              <div class="cp-m-value">{{ formatCount(analyticsData.totalViews) }}</div>
            </div>
            <div class="cp-kpi-box">
              <div class="cp-m-label">近{{ statDays }}日总点赞</div>
              <div class="cp-m-value">{{ formatCount(analyticsData.totalLikes) }}</div>
            </div>
            <div class="cp-kpi-box">
              <div class="cp-m-label">近{{ statDays }}日总收藏</div>
              <div class="cp-m-value">{{ formatCount(analyticsData.totalFavorites) }}</div>
            </div>
          </div>

          <div ref="chartEl" style="width: 100%; height: 340px; margin-top: 20px" />

          <div v-if="analyticsData.topNotes.length" style="margin-top: 24px">
            <div class="cp-card-title" style="font-size: 15px; margin-bottom: 12px">🔥 个人爆款笔记排行（Top 5）</div>
            <el-table :data="analyticsData.topNotes" style="width: 100%">
              <el-table-column prop="title" label="笔记标题" min-width="240" />
              <el-table-column prop="channel" label="频道" width="90" />
              <el-table-column prop="viewCount" label="浏览" width="90" />
              <el-table-column prop="likeCount" label="点赞" width="90" />
              <el-table-column prop="favoriteCount" label="收藏" width="90" />
              <el-table-column label="热度" width="90">
                <template #default="{ row }">{{ Math.round(Number(row.hotScore || 0)) }}</template>
              </el-table-column>
            </el-table>
          </div>
        </div>

        <!-- ===================== 5. 活动中心 / 笔记灵感 / Builder / 学院 / 百科 ===================== -->
        <div v-else class="cp-card">
          <div class="cp-section-head" style="margin-bottom: 16px">
            <div class="cp-card-title" style="margin-bottom: 0">{{ sectionTitleMap[activeSection] }}</div>
            <el-button type="danger" round size="small" @click="openComposer('image')">立即去创作</el-button>
          </div>

          <div v-if="activeSection === 'inspiration'" class="cp-inspiration-grid">
            <div v-for="idea in inspirationCards" :key="idea.title" class="cp-idea-card">
              <div class="cp-idea-tag"># {{ idea.topic }}</div>
              <div class="cp-idea-title">{{ idea.title }}</div>
              <div class="cp-idea-desc">{{ idea.desc }}</div>
              <el-button size="small" round type="danger" plain @click="useInspiration(idea)">带话题创作</el-button>
            </div>
          </div>

          <div v-else-if="activeSection === 'activities'" class="cp-activity-cards">
            <div v-for="act in hotActivities" :key="act.title" class="cp-act-full-card">
              <div class="cp-act-cover lg" :style="{ background: act.bg }">{{ act.badge }}</div>
              <div class="cp-act-full-body">
                <div class="cp-act-title">{{ act.title }}</div>
                <div class="cp-act-date">活动时间：{{ act.date }}</div>
                <div class="cp-act-desc">{{ act.desc }}</div>
              </div>
              <el-button round type="danger" size="small" @click="joinActivity(act)">参与投稿</el-button>
            </div>
          </div>

          <div v-else class="cp-simple-cards">
            <div v-for="item in extraSectionCards[activeSection]" :key="item.title" class="cp-simple-card">
              <div class="cp-simple-title">{{ item.title }}</div>
              <div class="cp-simple-desc">{{ item.desc }}</div>
            </div>
          </div>
        </div>
      </main>
    </div>

    <!-- 悬浮客服入口（仿官网右下角气泡） -->
    <button class="cp-float-help" title="创作客服" @click="ElMessage.info('创作服务顾问在线，有任何发布或审核问题可随时咨询')">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
        <path d="M21 11.5a8.5 8.5 0 0 1-12.4 7.5L3 20.5l1.6-4.9A8.5 8.5 0 1 1 21 11.5z" stroke-linejoin="round" />
        <circle cx="9.5" cy="11.5" r="1" fill="currentColor" stroke="none" />
        <circle cx="14.5" cy="11.5" r="1" fill="currentColor" stroke="none" />
      </svg>
    </button>

    <!-- 开播引导弹窗 -->
    <el-dialog v-model="liveDialogVisible" title="开启小红书直播" width="440px">
      <p style="font-size: 14px; color: var(--xhs-text-secondary); line-height: 1.7">
        请使用「小红书电脑直播助手」或手机端开播功能，支持 1080P 高清推流、商品挂载与实时弹幕互动。
      </p>
      <template #footer>
        <el-button round @click="liveDialogVisible = false">稍后再说</el-button>
        <el-button type="danger" round @click="liveDialogVisible = false; ElMessage.success('已复制推流配置，请在直播助手中开启直播')">
          打开直播助手
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'

type SectionKey = 'home' | 'compose' | 'notes' | 'analytics' | 'activities' | 'inspiration' | 'tools' | 'skills' | 'academy' | 'wiki'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const activeSection = ref<SectionKey>('home')
const sidebarCollapsed = ref(false)
const builderOpen = ref(true)
const overviewTab = ref<'note' | 'live'>('note')
const statDays = ref<7 | 30>(7)
const liveDialogVisible = ref(false)

// 创作编辑器状态（默认预置待上传素材与测试文案，便于一键上传至 MinIO 与演示）
interface StagedImageItem {
  name: string
  url: string
  mime: string
  sizeLabel: string
  uploaded: boolean
}

const DEFAULT_IMAGE_TITLE = '周末城市慢生活｜3 个让我瞬间充电的宝藏角落'
const DEFAULT_IMAGE_CONTENT =
  '这周给自己放了半天假，整理了 3 张实拍图分享给大家：图 1 是街角超香的手冲咖啡馆，图 2 是傍晚光线绝美的河岸步道，图 3 是整理完后的极简书桌，下周继续元气满满！'
const DEFAULT_VIDEO_TITLE = '【实拍Vlog】周末去海边看一场橘子海日落'
const DEFAULT_VIDEO_CONTENT =
  '把周末拍到的治愈系画面分享给大家，全程原片直出，配上海风声特别解压！'

const PRESET_VIDEOS: Record<'ocean' | 'flower', { name: string; url: string; poster: string; sizeLabel: string }> = {
  ocean: {
    name: '测试视频-海边日落.mp4',
    url: '/media/sunset-ocean.mp4',
    poster: '/media/demo-walk.jpg',
    sizeLabel: '1.7 MB'
  },
  flower: {
    name: '测试视频-春日花园.mp4',
    url: '/media/flower.mp4',
    poster: '/media/demo-coffee.jpg',
    sizeLabel: '1.1 MB'
  }
}

function createDefaultStagedImages(): StagedImageItem[] {
  return [
    { name: '测试图片-1-咖啡探店.jpg', url: '/media/demo-coffee.jpg', mime: 'image/jpeg', sizeLabel: '221 KB', uploaded: false },
    { name: '测试图片-2-城市漫步.jpg', url: '/media/demo-walk.jpg', mime: 'image/jpeg', sizeLabel: '162 KB', uploaded: false },
    { name: '测试图片-3-极简桌面.jpg', url: '/media/demo-desk.jpg', mime: 'image/jpeg', sizeLabel: '86 KB', uploaded: false }
  ]
}

const editingNoteId = ref<number | null>(null)
const postType = ref<'video' | 'image'>('image')
const uploadingStaged = ref(false)
const stagedImages = ref<StagedImageItem[]>(createDefaultStagedImages())
const selectedPresetVideoKey = ref<'ocean' | 'flower'>('ocean')
const stagedVideo = reactive({
  ...PRESET_VIDEOS.ocean,
  uploadedUrl: ''
})
const topicsText = ref('周末去哪儿, 城市漫步')
const newImgUrl = ref('')
const imageList = ref<string[]>([])
const videoUrl = ref('')
const videoPoster = ref('/media/demo-walk.jpg')
const form = reactive({
  title: DEFAULT_IMAGE_TITLE,
  content: DEFAULT_IMAGE_CONTENT,
  channel: '生活'
})

function selectPresetVideo() {
  const preset = PRESET_VIDEOS[selectedPresetVideoKey.value]
  stagedVideo.name = preset.name
  stagedVideo.url = preset.url
  stagedVideo.poster = preset.poster
  stagedVideo.sizeLabel = preset.sizeLabel
  stagedVideo.uploadedUrl = ''
  videoPoster.value = preset.poster
}

function applyDefaultComposerDraft(type: 'image' | 'video') {
  if (type === 'video') {
    selectPresetVideo()
    if (!form.title || form.title === DEFAULT_IMAGE_TITLE) {
      form.title = DEFAULT_VIDEO_TITLE
      form.content = DEFAULT_VIDEO_CONTENT
      form.channel = '视频'
      topicsText.value = '日常记录, 治愈风景'
    }
  } else {
    if (stagedImages.value.length === 0) {
      stagedImages.value = createDefaultStagedImages()
    }
    if (!form.title || form.title === DEFAULT_VIDEO_TITLE) {
      form.title = DEFAULT_IMAGE_TITLE
      form.content = DEFAULT_IMAGE_CONTENT
      form.channel = '生活'
      topicsText.value = '周末去哪儿, 城市漫步'
    }
  }
}

function resetComposerForm() {
  form.title = ''
  form.content = ''
  topicsText.value = ''
  imageList.value = []
  videoUrl.value = ''
  videoPoster.value = ''
  stagedImages.value = createDefaultStagedImages()
  selectPresetVideo()
  ElMessage.info('已清空当前表单，仍可一键上传预置素材或手动拖拽文件')
}

async function fetchUrlAsFile(url: string, filename: string, mime: string): Promise<File> {
  const resp = await fetch(url)
  if (!resp.ok) throw new Error(`读取预置素材失败: ${filename}`)
  const blob = await resp.blob()
  return new File([blob], filename, { type: mime || blob.type })
}

async function uploadStagedImagesToMinio() {
  if (stagedImages.value.length === 0) return
  uploadingStaged.value = true
  try {
    for (const item of stagedImages.value) {
      if (item.uploaded) continue
      const file = await fetchUrlAsFile(item.url, item.name, item.mime)
      const fd = new FormData()
      fd.append('file', file)
      const res: any = await http.post('/media/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
      imageList.value.push(res.url)
      item.uploaded = true
    }
    ElMessage.success('预置图片已全部上传至 MinIO')
  } finally {
    uploadingStaged.value = false
  }
}

async function uploadStagedVideoToMinio() {
  uploadingStaged.value = true
  try {
    const videoFile = await fetchUrlAsFile(stagedVideo.url, stagedVideo.name, 'video/mp4')
    const fd = new FormData()
    fd.append('file', videoFile)
    const res: any = await http.post('/media/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    videoUrl.value = res.url
    stagedVideo.uploadedUrl = res.url

    const posterFile = await fetchUrlAsFile(stagedVideo.poster, 'video-poster.jpg', 'image/jpeg')
    const pfd = new FormData()
    pfd.append('file', posterFile)
    const pRes: any = await http.post('/media/upload', pfd, { headers: { 'Content-Type': 'multipart/form-data' } })
    videoPoster.value = pRes.url

    ElMessage.success('预置视频与封面已上传至 MinIO')
  } finally {
    uploadingStaged.value = false
  }
}

function fillDemoMedia() {
  if (postType.value === 'video') {
    videoUrl.value = stagedVideo.url
    videoPoster.value = stagedVideo.poster
    form.channel = '视频'
    if (!form.title) form.title = DEFAULT_VIDEO_TITLE
    if (!form.content) form.content = DEFAULT_VIDEO_CONTENT
    if (!topicsText.value) topicsText.value = '日常记录, 治愈风景'
  } else {
    imageList.value = ['/media/demo-coffee.jpg', '/media/demo-walk.jpg', '/media/demo-desk.jpg']
    if (!form.title) form.title = DEFAULT_IMAGE_TITLE
    if (!form.content) form.content = DEFAULT_IMAGE_CONTENT
    if (!topicsText.value) topicsText.value = '周末去哪儿, 城市漫步'
  }
  ElMessage.success('已填充本地示例素材与文案')
}

// 真实数据：我的笔记 + 创作者数据
const myNotes = ref<any[]>([])
const statusFilter = ref('')
const analyticsData = reactive({
  totalNotes: 0,
  totalViews: 0,
  totalLikes: 0,
  totalFavorites: 0,
  topNotes: [] as any[],
  dailyTrend: [] as any[]
})

const chartEl = ref<HTMLElement | null>(null)
let chart: echarts.ECharts | null = null

const totalLikesAndFavs = computed(() =>
  myNotes.value.reduce((acc, n) => acc + (n.likeCount || 0) + (n.favoriteCount || 0), 0)
)

const dateRangeLabel = computed(() => {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - (statDays.value - 1))
  const fmt = (d: Date) => `${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return `${fmt(start)} 至 ${fmt(end)}`
})

function formatCount(n: number) {
  if (n >= 10000) return `${(n / 10000).toFixed(1)} 万`
  return n.toLocaleString()
}

const metricGroups = computed(() => {
  const views = analyticsData.totalViews
  const likes = analyticsData.totalLikes
  const favs = analyticsData.totalFavorites
  const watchCount = Math.round(views * 0.1)
  const comments = Math.max(0, Math.round(likes * 0.12))
  const shares = Math.max(0, Math.round(favs * 0.2))
  const followers = auth.user?.followerCount ?? 0

  return [
    [
      { label: '曝光数', value: formatCount(views), delta: views > 0 ? '+128%' : '-' },
      { label: '观看数', value: formatCount(watchCount), delta: watchCount > 0 ? '+64%' : '-' },
      { label: '封面点击率', value: views > 0 ? '8.8 %' : '0.0 %', delta: views > 0 ? '+12%' : '-' },
      { label: '视频完播率', value: views > 0 ? '43.2 %' : '0.0 %', delta: views > 0 ? '+21%' : '-' }
    ],
    [
      { label: '点赞数', value: formatCount(likes), delta: likes > 0 ? '+86%' : '-' },
      { label: '评论数', value: formatCount(comments), delta: comments > 0 ? '+15%' : '-' },
      { label: '收藏数', value: formatCount(favs), delta: favs > 0 ? '+140%' : '-' },
      { label: '分享数', value: formatCount(shares), delta: shares > 0 ? '+52%' : '-' }
    ],
    [
      { label: '净涨粉', value: formatCount(followers), delta: followers > 0 ? '+35%' : '-' },
      { label: '新增关注', value: formatCount(followers), delta: followers > 0 ? '+35%' : '-' },
      { label: '取消关注', value: '0', delta: '-' },
      { label: '主页访客', value: formatCount(Math.max(followers * 3, Math.round(watchCount * 0.15))), delta: views > 0 ? '+42%' : '-' }
    ]
  ]
})

const hotActivities = [
  {
    title: 'RED精选作者评选',
    date: '12-04 至 12-25',
    badge: '精选',
    topic: 'RED精选作者',
    bg: 'linear-gradient(135deg, #f6d365 0%, #fda085 100%)',
    desc: '带官方话题发布优质原创图文或视频笔记，赢取流量曝光扶持。'
  },
  {
    title: '此刻存档计划',
    date: '12-01 至 01-31',
    badge: '存档',
    topic: '此刻存档计划',
    bg: 'linear-gradient(135deg, #0f172a 0%, #1d4ed8 100%)',
    desc: '记录这一年的高光瞬间与日常片段，生成你的年度回忆档案。'
  },
  {
    title: 'Pick你的每周时刻',
    date: '08-04 至 12-31',
    badge: 'Pick',
    topic: '每周时刻',
    bg: 'linear-gradient(135deg, #38bdf8 0%, #6366f1 100%)',
    desc: '每周分享一件提升幸福感的小事，连续打卡解锁作者徽章。'
  },
  {
    title: '6万奖金征集年度存档小工具',
    date: '12-04 至 12-21',
    badge: '赏金',
    topic: '年度存档小工具',
    bg: 'linear-gradient(135deg, #78350f 0%, #d97706 100%)',
    desc: '面向 Builder hub 开发者与创作者征集创意互动工具。'
  },
  {
    title: '打开面板看世界',
    date: '12-03 至 12-20',
    badge: '世界',
    topic: '打开面板看世界',
    bg: 'linear-gradient(135deg, #059669 0%, #34d399 100%)',
    desc: '分享你的旅行攻略、城市漫步路线与摄影大片。'
  }
]

const inspirationCards = [
  { topic: '周末去哪儿', title: '城市隐藏咖啡馆与漫步路线', desc: '3~5 张氛围感实拍图 + 人均消费与机位指南，更容易获得收藏。', channel: '旅行' },
  { topic: '极简桌面改造', title: '我的高效学习/工作桌面分享', desc: '展示前后对比图与实用好物清单，科技与生活频道热度持续走高。', channel: '科技' },
  { topic: '一人食食谱', title: '15 分钟快手减脂晚餐教程', desc: '分步骤图文展示食材比例与成品特写，互动率表现优秀。', channel: '美食' }
]

const sectionTitleMap: Record<string, string> = {
  activities: '活动中心',
  inspiration: '笔记灵感',
  tools: 'Builder hub · 小工具',
  skills: 'Builder hub · Red Skill',
  academy: '创作学院',
  wiki: '创作百科'
}

const extraSectionCards: Record<string, { title: string; desc: string }[]> = {
  tools: [
    { title: '封面比例裁剪助手', desc: '一键生成 3:4 竖版推荐封面，自动保留主体构图并提升点击率。' },
    { title: '话题热度诊断', desc: '根据所属频道推荐高互动长尾标签，助力冷启动分发。' }
  ],
  skills: [
    { title: 'Red Skill 创作工作流', desc: '将灵感收集、图片整理与合规预检串联为标准化发布流程。' },
    { title: '多图轮播排版规范', desc: '首图突出核心卖点，后续图文按步骤展开，阅读完成率更高。' }
  ],
  academy: [
    { title: '新手创作者起号指南', desc: '从定位选择、封面设计到前 10 篇笔记数据复盘的完整教程。' },
    { title: '如何写出高收藏干货笔记', desc: '结构化标题公式与实用清单模板拆解。' }
  ],
  wiki: [
    { title: '社区审核规则与申诉说明', desc: '了解机审敏感词校验、人工复审流转及驳回后申诉流程。' },
    { title: '创作者权益与等级体系', desc: '粉丝数达到不同里程碑后自动解锁买手合作与作者任务权益。' }
  ]
}

watch(postType, (val) => {
  if (editingNoteId.value) return
  if (val === 'video') form.channel = '视频'
  applyDefaultComposerDraft(val)
})

function handlePublishCommand(cmd: 'image' | 'video') {
  openComposer(cmd)
}

function toggleBuilderHub() {
  if (sidebarCollapsed.value) {
    sidebarCollapsed.value = false
    builderOpen.value = true
    activeSection.value = 'tools'
    return
  }
  builderOpen.value = !builderOpen.value
}

function openComposer(type: 'image' | 'video') {
  editingNoteId.value = null
  postType.value = type
  applyDefaultComposerDraft(type)
  activeSection.value = 'compose'
}

function cancelEdit() {
  editingNoteId.value = null
  form.title = ''
  form.content = ''
  topicsText.value = ''
  imageList.value = []
  videoUrl.value = ''
  videoPoster.value = ''
  activeSection.value = 'notes'
}

async function startEditNote(noteId: number) {
  const detail: any = await http.get(`/notes/${noteId}`)
  editingNoteId.value = detail.id
  form.title = detail.title || ''
  form.content = detail.content || ''
  form.channel = detail.channel || '生活'
  topicsText.value = (detail.topics || []).join(', ')
  const urls: string[] = detail.imageUrls || []
  const video = urls.find((u) => /\.(mp4|webm|mov)(\?|$)/i.test(u))
  if (video) {
    postType.value = 'video'
    videoUrl.value = video
    videoPoster.value = detail.coverUrl || ''
    imageList.value = []
  } else {
    postType.value = 'image'
    imageList.value = urls.length ? [...urls] : (detail.coverUrl ? [detail.coverUrl] : [])
    videoUrl.value = ''
    videoPoster.value = ''
  }
  activeSection.value = 'compose'
}

function joinActivity(act: { title: string; topic: string }) {
  topicsText.value = `${act.topic}, 原创分享`
  form.title = ''
  openComposer('image')
  ElMessage.success(`已带上活动话题 #${act.topic}`)
}

function useInspiration(idea: { topic: string; title: string; channel: string }) {
  topicsText.value = idea.topic
  form.title = idea.title
  form.channel = idea.channel
  openComposer('image')
}

function showConvention() {
  ElMessageBox.alert(
    '真诚分享，友好互动。请发布原创、真实、有价值的内容，遵守法律法规与社区规范，共同维护温暖多元的红书社区。',
    '小红书社区公约',
    { confirmButtonText: '我知道了', roundButton: true }
  )
}

function handleLogout() {
  auth.logout()
  router.push('/login')
}

function statusTagType(s: string) {
  if (s === 'PUBLISHED') return 'success'
  if (s === 'REJECTED' || s === 'TAKEDOWN') return 'danger'
  if (s === 'PENDING_REVIEW' || s === 'APPEALING') return 'warning'
  return 'info'
}

function statusText(s: string) {
  const map: Record<string, string> = {
    DRAFT: '草稿',
    PENDING_REVIEW: '待审核',
    PUBLISHED: '已发布',
    REJECTED: '已驳回',
    APPEALING: '申诉中',
    TAKEDOWN: '已下架'
  }
  return map[s] || s
}

async function loadMyNotes() {
  try {
    const res: any = await http.get('/notes/mine', {
      params: { status: statusFilter.value || undefined, page: 1, size: 50 }
    })
    myNotes.value = res.records || []
  } catch {
    myNotes.value = []
  }
}

async function loadAnalytics(days: 7 | 30) {
  try {
    const res: any = await http.get('/analytics/creator', { params: { days } })
    analyticsData.totalNotes = res.totalNotes || 0
    analyticsData.totalViews = res.totalViews || 0
    analyticsData.totalLikes = res.totalLikes || 0
    analyticsData.totalFavorites = res.totalFavorites || 0
    analyticsData.topNotes = res.topNotes || []
    analyticsData.dailyTrend = res.dailyTrend || []
    if (activeSection.value === 'analytics') {
      await renderChart()
    }
  } catch {
    // ignore if empty
  }
}

async function switchDays(days: 7 | 30) {
  statDays.value = days
  await loadAnalytics(days)
}

async function openAnalyticsSection() {
  activeSection.value = 'analytics'
  await renderChart()
}

async function renderChart() {
  await nextTick()
  if (!chartEl.value) return
  if (chart) chart.dispose()
  chart = echarts.init(chartEl.value)
  const trend = analyticsData.dailyTrend || []
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['曝光量', '点赞数', '收藏数'], textStyle: { color: '#888' } },
    grid: { left: 56, right: 24, top: 44, bottom: 32 },
    xAxis: { type: 'category', data: trend.map((d: any) => d.statDate), axisLabel: { color: '#888' } },
    yAxis: { type: 'value', axisLabel: { color: '#888' } },
    series: [
      {
        name: '曝光量',
        type: 'line',
        smooth: true,
        showSymbol: true,
        areaStyle: { color: 'rgba(255, 36, 66, 0.08)' },
        data: trend.map((d: any) => d.viewCount),
        itemStyle: { color: '#ff2442' }
      },
      { name: '点赞数', type: 'line', smooth: true, showSymbol: true, data: trend.map((d: any) => d.likeCount), itemStyle: { color: '#f59e0b' } },
      { name: '收藏数', type: 'line', smooth: true, showSymbol: true, data: trend.map((d: any) => d.favoriteCount), itemStyle: { color: '#3b82f6' } }
    ]
  })
}

async function submitDraft(id: number) {
  await http.post(`/notes/${id}/submit`)
  ElMessage.success('已提交审核队列')
  loadMyNotes()
}

async function appealNote(id: number) {
  const { value } = await ElMessageBox.prompt('请填写申诉说明', '发起笔记申诉', {
    confirmButtonText: '提交申诉',
    cancelButtonText: '取消'
  })
  await http.post(`/notes/${id}/appeal`, { reason: value || '请求人工复核' })
  ElMessage.success('已提交申诉')
  loadMyNotes()
}

async function removeNote(id: number) {
  await ElMessageBox.confirm('确定删除这篇笔记吗？删除后不可恢复。', '删除确认', { type: 'warning' })
  await http.delete(`/notes/${id}`)
  ElMessage.success('已删除')
  loadMyNotes()
}

function addImageUrl() {
  const u = newImgUrl.value.trim()
  if (!u) return
  if (imageList.value.length >= 9) {
    ElMessage.warning('最多添加 9 张图片')
    return
  }
  imageList.value.push(u)
  newImgUrl.value = ''
}

async function uploadImageToMinio(opts: any) {
  const fd = new FormData()
  fd.append('file', opts.file)
  const res: any = await http.post('/media/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  imageList.value.push(res.url)
  ElMessage.success('图片已上传至 MinIO')
}

async function uploadVideoToMinio(opts: any) {
  const fd = new FormData()
  fd.append('file', opts.file)
  const res: any = await http.post('/media/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  videoUrl.value = res.url
  ElMessage.success('视频已上传至 MinIO')
}

async function save(submitImmediately: boolean) {
  // 若尚未手动上传且存在预置待上传素材，自动先执行 MinIO 真实上传
  if (!editingNoteId.value) {
    if (postType.value === 'image' && imageList.value.length === 0 && stagedImages.value.length > 0) {
      await uploadStagedImagesToMinio()
    } else if (postType.value === 'video' && !videoUrl.value) {
      await uploadStagedVideoToMinio()
    }
  }

  const topics = topicsText.value.split(/[,，]/).map((s) => s.trim()).filter(Boolean)
  const coverUrl = postType.value === 'video' ? videoPoster.value : (imageList.value[0] || '')
  const imageUrls = postType.value === 'video' ? [videoUrl.value, videoPoster.value].filter(Boolean) : imageList.value

  const payload = {
    title: form.title,
    content: form.content,
    channel: form.channel,
    coverUrl,
    imageUrls,
    topics,
    submitImmediately
  }
  const isEditing = Boolean(editingNoteId.value)
  const res: any = isEditing
    ? await http.put(`/notes/${editingNoteId.value}`, payload)
    : await http.post('/notes', payload)

  if (res.status === 'REJECTED') {
    ElMessage.warning(`已触发机审拦截：${res.rejectReason}`)
  } else if (submitImmediately) {
    ElMessage.success(isEditing ? '修改已保存并重新提交审核' : '已提交审核队列，可在「笔记管理」查看审核进度')
  } else {
    ElMessage.success(isEditing ? '笔记修改已保存' : '已保存至草稿箱')
  }
  editingNoteId.value = null
  imageList.value = []
  videoUrl.value = ''
  stagedImages.value = createDefaultStagedImages()
  selectPresetVideo()
  applyDefaultComposerDraft(postType.value)
  await loadMyNotes()
  activeSection.value = 'notes'
}

watch(
  () => route.query.tab,
  (tab) => {
    if (tab === 'live') {
      activeSection.value = 'home'
      overviewTab.value = 'live'
    } else if (tab === 'analytics') {
      openAnalyticsSection()
    }
  }
)

watch(
  () => route.query.editId,
  (editId) => {
    const id = Number(editId)
    if (id > 0) {
      startEditNote(id)
    }
  }
)

onMounted(() => {
  if (route.query.tab === 'live') {
    overviewTab.value = 'live'
  } else if (route.query.tab === 'analytics') {
    activeSection.value = 'analytics'
  }
  const editId = Number(route.query.editId)
  if (editId > 0) {
    startEditNote(editId)
  }
  loadMyNotes()
  loadAnalytics(7)
})
</script>

<style scoped>
.creator-platform {
  min-height: 100vh;
  background: var(--xhs-surface);
  color: var(--xhs-text);
  display: flex;
  flex-direction: column;
}

/* 顶部栏 */
.cp-header {
  position: sticky;
  top: 0;
  z-index: 40;
  height: 60px;
  background: var(--xhs-sidebar-bg);
  border-bottom: 1px solid var(--xhs-border);
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.cp-header-left {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.cp-logo-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--xhs-red);
  color: #fff;
  font-weight: 800;
  font-size: 16px;
  padding: 4px 12px;
  border-radius: 999px;
  line-height: 1.25;
}

.cp-brand-title {
  font-size: 17px;
  font-weight: 600;
  color: var(--xhs-text);
}

.cp-header-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.cp-back-home {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: 1px solid var(--xhs-border);
  background: transparent;
  color: var(--xhs-text-secondary);
  font-size: 13px;
  padding: 6px 12px;
  border-radius: 999px;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}

.cp-back-home svg {
  width: 15px;
  height: 15px;
}

.cp-back-home:hover {
  background: var(--xhs-surface);
  color: var(--xhs-text);
}

.cp-user-trigger {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border: none;
  background: transparent;
  color: var(--xhs-text);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 999px;
}

.cp-user-trigger:hover {
  background: var(--xhs-surface);
}

.cp-user-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
}

.cp-avatar-fallback {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--xhs-red);
  color: #fff;
  font-weight: 700;
  font-size: 13px;
}

.cp-chevron {
  width: 14px;
  height: 14px;
  color: var(--xhs-muted);
}

/* 主体布局 */
.cp-body {
  display: flex;
  flex: 1;
  min-height: calc(100vh - 60px);
}

/* 左侧创作侧边栏 */
.cp-sidebar {
  width: 204px;
  flex-shrink: 0;
  background: var(--xhs-sidebar-bg);
  border-right: 1px solid var(--xhs-border);
  padding: 18px 14px 14px;
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 60px;
  height: calc(100vh - 60px);
  z-index: 30;
  transition: width 0.2s ease;
}

.cp-sidebar.collapsed {
  width: 72px;
  padding: 18px 10px 14px;
}

.cp-publish-wrap {
  margin-bottom: 16px;
}

.cp-publish-cta {
  width: 100%;
  height: 42px;
  border: none;
  border-radius: 999px;
  background: var(--xhs-red);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  transition: background 0.16s ease;
}

.cp-publish-cta:hover {
  background: var(--xhs-red-hover);
}

.cp-cta-plus {
  width: 18px;
  height: 18px;
  flex-shrink: 0;
}

.cp-cta-arrow {
  width: 15px;
  height: 15px;
  opacity: 0.9;
}

.cp-nav {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  overflow-y: auto;
}

.cp-nav-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 12px;
  border: none;
  background: transparent;
  color: var(--xhs-text-secondary);
  font-size: 14px;
  font-weight: 500;
  padding: 10px 14px;
  border-radius: 10px;
  cursor: pointer;
  text-align: left;
  transition: background 0.15s, color 0.15s;
}

.cp-sidebar.collapsed .cp-nav-item,
.cp-sidebar.collapsed .cp-collapse-btn {
  justify-content: center;
  padding: 10px;
}

.cp-nav-item:hover {
  background: var(--xhs-surface);
  color: var(--xhs-text);
}

.cp-nav-item.active {
  background: var(--xhs-surface);
  color: var(--xhs-text);
  font-weight: 600;
}

.cp-nav-icon {
  width: 19px;
  height: 19px;
  flex-shrink: 0;
}

.cp-nav-label {
  flex: 1;
}

.cp-sub-chev {
  width: 14px;
  height: 14px;
  color: var(--xhs-muted);
  transition: transform 0.18s ease;
}

.cp-sub-chev.open {
  transform: rotate(180deg);
}

.cp-sub-nav {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-left: 34px;
  margin-bottom: 4px;
}

.cp-sub-item {
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 13px;
  padding: 8px 12px;
  border-radius: 8px;
  text-align: left;
  cursor: pointer;
}

.cp-sub-item:hover,
.cp-sub-item.active {
  background: var(--xhs-surface);
  color: var(--xhs-text);
}

.cp-collapse-btn {
  display: flex;
  align-items: center;
  gap: 10px;
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 13px;
  padding: 10px 14px;
  border-radius: 10px;
  cursor: pointer;
  margin-top: 8px;
}

.cp-collapse-btn:hover {
  background: var(--xhs-surface);
  color: var(--xhs-text);
}

/* 主内容区 */
.cp-main {
  flex: 1;
  min-width: 0;
  padding: 18px 22px 48px;
  max-width: 1260px;
  margin: 0 auto;
  width: 100%;
}

.cp-home-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 288px;
  gap: 16px;
  align-items: start;
}

.cp-home-center,
.cp-home-right {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.cp-card {
  background: var(--xhs-sidebar-bg);
  border-radius: 14px;
  padding: 20px 22px;
  border: 1px solid var(--xhs-border);
}

.cp-card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--xhs-text);
  margin-bottom: 16px;
}

.cp-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

/* 顶部账号与成长卡片 */
.cp-profile-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.cp-profile-left {
  display: flex;
  align-items: center;
  gap: 16px;
  flex: 1.25;
  min-width: 0;
}

.cp-profile-avatar {
  width: 58px;
  height: 58px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  border: 1px solid var(--xhs-border);
}

.cp-profile-meta {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.cp-name-line {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.cp-nickname {
  font-size: 17px;
  font-weight: 700;
  color: var(--xhs-text);
}

.cp-status-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  font-weight: 500;
  padding: 2px 9px;
  border-radius: 999px;
  background: rgba(22, 163, 74, 0.12);
  color: #16a34a;
}

.cp-status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #16a34a;
}

.cp-counts-line {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 13px;
  color: var(--xhs-text-secondary);
}

.cp-counts-line b {
  color: var(--xhs-text);
  font-size: 14px;
  margin-right: 3px;
}

.cp-bio-line {
  font-size: 12px;
  color: var(--xhs-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cp-profile-divider {
  width: 1px;
  height: 76px;
  background: var(--xhs-border);
  flex-shrink: 0;
}

.cp-growth-box {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-width: 0;
}

.cp-growth-content {
  flex: 1;
  min-width: 0;
}

.cp-growth-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--xhs-text);
  margin-bottom: 6px;
}

.cp-growth-perks {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: var(--xhs-text-secondary);
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.cp-text-link {
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 12px;
  cursor: pointer;
  padding: 0;
}

.cp-text-link:hover {
  color: var(--xhs-text);
}

.cp-growth-progress-label {
  font-size: 12px;
  color: var(--xhs-muted);
  margin-bottom: 5px;
}

.cp-growth-progress-label b {
  color: #2563eb;
}

.cp-growth-track {
  width: 100%;
  height: 5px;
  border-radius: 999px;
  background: var(--xhs-surface);
  overflow: hidden;
}

.cp-growth-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #38bdf8, #2563eb);
}

.cp-growth-mascot {
  flex-shrink: 0;
}

/* 新的创作三张入口卡 */
.cp-create-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.cp-create-tile {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 16px;
  border-radius: 12px;
  border: 1px solid transparent;
  cursor: pointer;
  text-align: left;
  transition: transform 0.16s ease, box-shadow 0.16s ease;
}

.cp-create-tile:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.06);
}

.tile-image {
  background: #fff5ec;
}

.tile-video {
  background: #edf5ff;
}

.tile-live {
  background: #fff0f2;
}

:global(html.dark) .tile-image {
  background: rgba(249, 115, 22, 0.14);
}
:global(html.dark) .tile-video {
  background: rgba(59, 130, 246, 0.14);
}
:global(html.dark) .tile-live {
  background: rgba(255, 36, 66, 0.14);
}

.tile-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}

.tile-icon svg {
  width: 22px;
  height: 22px;
}

.icon-orange {
  background: linear-gradient(135deg, #ff9f43, #ff6b2b);
}

.icon-blue {
  background: linear-gradient(135deg, #4f9cff, #2563eb);
}

.icon-pink {
  background: linear-gradient(135deg, #ff6b81, #ff2442);
}

.tile-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--xhs-text);
  margin-bottom: 4px;
}

.tile-desc {
  font-size: 12px;
  color: var(--xhs-muted);
  line-height: 1.4;
}

/* 数据总览 */
.cp-overview-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--xhs-border);
  margin-bottom: 14px;
}

.cp-overview-tabs {
  display: flex;
  gap: 24px;
}

.cp-ov-tab {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 15px;
  font-weight: 500;
  padding: 4px 0 12px;
  cursor: pointer;
}

.cp-ov-tab.active {
  color: var(--xhs-text);
  font-weight: 600;
}

.cp-ov-tab.active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 2px;
  border-radius: 999px;
  background: var(--xhs-text);
}

.cp-info-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 15px;
  height: 15px;
  border-radius: 50%;
  border: 1px solid var(--xhs-muted);
  font-size: 10px;
  color: var(--xhs-muted);
}

.cp-overview-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.cp-period-text {
  font-size: 12px;
  color: var(--xhs-muted);
}

.cp-range-seg {
  display: inline-flex;
  background: var(--xhs-surface);
  padding: 3px;
  border-radius: 8px;
  gap: 2px;
}

.cp-range-seg button {
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 6px;
  cursor: pointer;
}

.cp-range-seg button.active {
  background: var(--xhs-sidebar-bg);
  color: var(--xhs-text);
  font-weight: 600;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.08);
}

.cp-metrics-groups {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0;
}

.cp-metric-group {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px 14px;
  padding: 4px 18px;
}

.cp-metric-group:first-child {
  padding-left: 0;
}

.cp-metric-group:not(:last-child) {
  border-right: 1px dashed var(--xhs-border);
}

.cp-m-label {
  font-size: 12px;
  color: var(--xhs-muted);
  margin-bottom: 6px;
}

.cp-m-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--xhs-text);
  line-height: 1.2;
}

.cp-m-delta {
  font-size: 11px;
  color: var(--xhs-muted);
  margin-top: 5px;
}

.cp-m-delta .up {
  color: #ff4d4f;
  font-weight: 600;
  margin-left: 2px;
}

.cp-live-empty {
  text-align: center;
  padding: 28px 12px;
}

.cp-live-empty-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--xhs-text);
  margin-bottom: 6px;
}

.cp-live-empty-desc {
  font-size: 12px;
  color: var(--xhs-muted);
  margin-bottom: 14px;
}

/* 最新笔记 */
.cp-notes-empty {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 0 4px;
  font-size: 13px;
  color: var(--xhs-muted);
}

.cp-recent-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.cp-recent-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  border-radius: 10px;
  transition: background 0.14s;
}

.cp-recent-row:hover {
  background: var(--xhs-surface);
}

.cp-recent-thumb {
  width: 52px;
  height: 52px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.cp-recent-info {
  min-width: 0;
  flex: 1;
}

.cp-recent-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--xhs-text);
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cp-recent-sub {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: var(--xhs-muted);
}

/* 右侧平台公告 + 热门活动 */
.cp-notice-banner {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px;
  border-radius: 12px;
  background: linear-gradient(135deg, #fff1f3 0%, #ffe5e9 100%);
  cursor: pointer;
  transition: transform 0.15s;
}

:global(html.dark) .cp-notice-banner {
  background: rgba(255, 36, 66, 0.14);
}

.cp-notice-banner:hover {
  transform: translateY(-1px);
}

.cp-notice-badge {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  background: var(--xhs-red);
  color: #fff;
  font-size: 20px;
  font-weight: 800;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.cp-notice-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--xhs-red);
  margin-bottom: 2px;
}

.cp-notice-sub {
  font-size: 12px;
  color: var(--xhs-text-secondary);
}

.cp-muted-tip {
  font-size: 12px;
  color: var(--xhs-muted);
}

.cp-activity-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.cp-activity-item {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  padding: 4px;
  border-radius: 10px;
  transition: background 0.14s;
}

.cp-activity-item:hover {
  background: var(--xhs-surface);
}

.cp-act-cover {
  width: 46px;
  height: 46px;
  border-radius: 10px;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.cp-act-cover.lg {
  width: 56px;
  height: 56px;
  font-size: 14px;
}

.cp-act-meta {
  min-width: 0;
  flex: 1;
}

.cp-act-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--xhs-text);
  line-height: 1.4;
  margin-bottom: 3px;
}

.cp-act-date {
  font-size: 11px;
  color: var(--xhs-muted);
}

.cp-more-activities {
  width: 100%;
  margin-top: 14px;
  padding-top: 12px;
  border: none;
  border-top: 1px solid var(--xhs-border);
  background: transparent;
  color: var(--xhs-muted);
  font-size: 12px;
  cursor: pointer;
}

.cp-more-activities:hover {
  color: var(--xhs-text);
}

/* 编辑器视图 */
.cp-compose-wrap {
  max-width: 960px;
  margin: 0 auto;
}

.cp-studio-card {
  padding: 22px 28px 30px;
}

.studio-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--xhs-border);
  margin-bottom: 20px;
}

.studio-top-left {
  display: flex;
  align-items: center;
  gap: 24px;
}

.studio-back-btn {
  border: none;
  background: var(--xhs-surface);
  color: var(--xhs-text-secondary);
  font-size: 13px;
  padding: 6px 12px;
  border-radius: 999px;
  cursor: pointer;
  margin-bottom: 6px;
}

.studio-back-btn:hover {
  color: var(--xhs-text);
}

.studio-tabs {
  display: flex;
  gap: 28px;
}

.s-tab {
  position: relative;
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  font-size: 16px;
  font-weight: 500;
  padding: 8px 4px 14px;
  cursor: pointer;
}

.s-tab.active {
  color: var(--xhs-text);
  font-weight: 700;
}

.s-bar {
  position: absolute;
  left: 50%;
  bottom: 0;
  transform: translateX(-50%);
  width: 0;
  height: 3px;
  border-radius: 999px;
  background: var(--xhs-red);
  transition: width 0.2s;
}

.s-tab.active .s-bar {
  width: 28px;
}

.draft-pill {
  border: 1px solid var(--xhs-border);
  background: var(--xhs-surface);
  color: var(--xhs-text-secondary);
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 13px;
  cursor: pointer;
}

.upload-zone {
  margin-bottom: 18px;
}

.xhs-dragger :deep(.el-upload-dragger) {
  background: var(--xhs-surface);
  border: 1px dashed var(--xhs-border);
  border-radius: 14px;
  padding: 36px 20px;
}

.cloud-icon {
  font-size: 42px;
  margin-bottom: 10px;
  opacity: 0.75;
}

.drop-tip {
  font-size: 14px;
  color: var(--xhs-muted);
  margin-bottom: 16px;
}

.red-upload-btn {
  display: inline-block;
  background: var(--xhs-red);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  padding: 9px 28px;
  border-radius: 999px;
}

.spec-strip {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  padding: 14px 0 20px;
  border-bottom: 1px solid var(--xhs-border);
}

.spec-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--xhs-text);
  margin-bottom: 4px;
}

.spec-desc {
  font-size: 12px;
  color: var(--xhs-muted);
  line-height: 1.5;
}

.editor-section {
  padding-top: 18px;
}

.demo-fill-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.demo-fill-hint {
  font-size: 12px;
  color: var(--xhs-muted);
}

.demo-fill-btn {
  border: 1px solid var(--xhs-border);
  background: transparent;
  color: var(--xhs-text-secondary);
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 999px;
  cursor: pointer;
}

.demo-fill-btn:hover {
  background: var(--xhs-surface);
  color: var(--xhs-text);
}

.inline-add-row {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
}

.img-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 10px;
}

.img-tile {
  position: relative;
  aspect-ratio: 1;
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid var(--xhs-border);
}

.img-tile img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-tag {
  position: absolute;
  left: 6px;
  top: 6px;
  background: var(--xhs-red);
  color: #fff;
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
}

.del-img {
  position: absolute;
  right: 6px;
  top: 6px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  border: none;
  background: rgba(0, 0, 0, 0.65);
  color: #fff;
  font-size: 11px;
  cursor: pointer;
}

.video-preview {
  width: 100%;
  max-height: 240px;
  border-radius: 12px;
  background: #000;
}

.submit-row {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

/* 笔记管理与数据看板 */
.cp-filter-strip {
  margin-bottom: 16px;
}

.cp-table-note {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cp-table-thumb {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.cp-table-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--xhs-text);
}

.cp-table-sub {
  font-size: 12px;
  color: var(--xhs-muted);
  margin-top: 2px;
}

.cp-kpi-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.cp-kpi-box {
  background: var(--xhs-surface);
  border-radius: 12px;
  padding: 16px 18px;
}

/* 灵感 / 活动 / 其他子页 */
.cp-inspiration-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.cp-idea-card {
  background: var(--xhs-surface);
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: flex-start;
}

.cp-idea-tag {
  font-size: 12px;
  font-weight: 600;
  color: var(--xhs-red);
}

.cp-idea-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--xhs-text);
}

.cp-idea-desc {
  font-size: 13px;
  color: var(--xhs-muted);
  line-height: 1.5;
  flex: 1;
}

.cp-activity-cards {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.cp-act-full-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 16px;
  border-radius: 12px;
  background: var(--xhs-surface);
}

.cp-act-full-body {
  flex: 1;
}

.cp-act-desc {
  font-size: 12px;
  color: var(--xhs-text-secondary);
  margin-top: 4px;
}

.cp-simple-cards {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

.cp-simple-card {
  background: var(--xhs-surface);
  border-radius: 12px;
  padding: 18px;
}

.cp-simple-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--xhs-text);
  margin-bottom: 6px;
}

.cp-simple-desc {
  font-size: 13px;
  color: var(--xhs-muted);
  line-height: 1.6;
}

/* 右下角悬浮客服 */
.cp-float-help {
  position: fixed;
  right: 24px;
  bottom: 24px;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: 1px solid var(--xhs-border);
  background: var(--xhs-sidebar-bg);
  color: var(--xhs-text-secondary);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.1);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 50;
}

.cp-float-help svg {
  width: 22px;
  height: 22px;
}

@media (max-width: 1120px) {
  .cp-home-grid {
    grid-template-columns: 1fr;
  }
  .cp-profile-card {
    flex-direction: column;
    align-items: stretch;
  }
  .cp-profile-divider {
    width: 100%;
    height: 1px;
  }
  .cp-create-grid,
  .cp-metrics-groups,
  .cp-inspiration-grid {
    grid-template-columns: 1fr;
  }
  .cp-metric-group {
    padding: 12px 0;
    border-right: none !important;
    border-bottom: 1px dashed var(--xhs-border);
  }
}

@media (max-width: 768px) {
  .cp-header {
    padding: 0 12px;
    height: 52px;
  }
  .cp-brand-title {
    font-size: 14px;
  }
  .cp-user-name {
    display: none;
  }
  .cp-body {
    flex-direction: column;
  }
  .cp-sidebar {
    width: 100% !important;
    height: auto !important;
    position: static !important;
    border-right: none;
    border-bottom: 1px solid var(--xhs-border);
    padding: 8px 10px !important;
    flex-direction: row;
    align-items: center;
    gap: 8px;
    overflow-x: auto;
    scrollbar-width: none;
  }
  .cp-sidebar::-webkit-scrollbar {
    display: none;
  }
  .cp-publish-wrap {
    margin-bottom: 0 !important;
    flex-shrink: 0;
  }
  .cp-publish-cta {
    padding: 7px 12px !important;
    font-size: 13px !important;
    white-space: nowrap;
  }
  .cp-nav {
    flex-direction: row !important;
    gap: 4px !important;
    flex: none !important;
  }
  .cp-nav-item {
    padding: 7px 10px !important;
    white-space: nowrap;
    font-size: 13px !important;
  }
  .cp-sub-nav,
  .cp-collapse-btn,
  .cp-sub-chev {
    display: none !important;
  }
  .cp-main {
    padding: 12px 10px 32px !important;
  }
  .cp-card {
    padding: 14px !important;
  }
  .studio-top {
    flex-wrap: wrap;
    gap: 10px;
  }
  .spec-strip {
    grid-template-columns: 1fr;
    gap: 10px;
  }
  .img-grid {
    grid-template-columns: repeat(3, 1fr);
  }
  .cp-kpi-row {
    grid-template-columns: repeat(2, 1fr);
  }
  .cp-simple-cards {
    grid-template-columns: 1fr;
  }
  .cp-float-help {
    right: 14px;
    bottom: 14px;
  }
}

.staged-media-box {
  margin-top: 14px;
  padding: 14px 16px;
  border-radius: 14px;
  background: var(--xhs-surface);
  border: 1px dashed var(--xhs-border);
}

.staged-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.staged-title-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
}

.staged-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(255, 36, 66, 0.12);
  color: var(--xhs-red);
  font-size: 11px;
  font-weight: 700;
}

.staged-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--xhs-text);
}

.staged-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.staged-img-list {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.staged-video-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.staged-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 10px;
  background: var(--xhs-sidebar-bg);
  border: 1px solid var(--xhs-border);
  min-width: 0;
}

.staged-thumb {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.staged-meta {
  flex: 1;
  min-width: 0;
}

.staged-name {
  font-size: 12px;
  font-weight: 600;
  color: var(--xhs-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.staged-sub {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 3px;
  font-size: 11px;
  color: var(--xhs-muted);
}

.staged-status {
  color: #f59e0b;
  font-weight: 600;
}

.staged-status.done {
  color: #10b981;
}

.staged-del {
  border: none;
  background: transparent;
  color: var(--xhs-muted);
  cursor: pointer;
  padding: 2px 4px;
  font-size: 12px;
}

.staged-del:hover {
  color: var(--xhs-red);
}

@media (max-width: 768px) {
  .staged-img-list {
    grid-template-columns: 1fr;
  }
}
</style>
