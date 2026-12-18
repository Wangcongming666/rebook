<template>
  <div class="chat-shell" :class="{ 'mobile-in-room': mobileInRoom }">
    <!-- 左侧会话列表（仿小红书官网消息页左栏） -->
    <aside class="chat-list-pane">
      <div class="pane-head">
        <h3>消息</h3>
        <el-popover placement="bottom-end" :width="240" trigger="click">
          <template #reference>
            <button class="new-chat-btn">+ 发起聊天</button>
          </template>
          <div class="contact-picker">
            <div class="picker-title">选择社区好友开始私信</div>
            <div
              v-for="u in contacts"
              :key="u.id"
              class="contact-item"
              @click="startChatWith(u)"
            >
              <img :src="u.avatarUrl" class="c-av" alt="u" />
              <span>{{ u.nickname }}</span>
            </div>
          </div>
        </el-popover>
      </div>

      <div v-if="conversations.length === 0" class="empty-side">
        <div class="empty-icon">💬</div>
        <div>暂无消息</div>
      </div>

      <div v-else class="conv-scroll">
        <div
          v-for="c in conversations"
          :key="c.peerId"
          class="conv-item"
          :class="{ active: activePeer?.id === c.peerId }"
          @click="selectPeer({ id: c.peerId, nickname: c.peerNickname, avatarUrl: c.peerAvatar })"
        >
          <div class="av-wrap">
            <img :src="c.peerAvatar" class="conv-av" alt="peer" />
            <span v-if="c.unreadCount > 0" class="conv-dot">{{ c.unreadCount }}</span>
          </div>
          <div class="conv-meta">
            <div class="conv-top">
              <span class="conv-nick">{{ c.peerNickname }}</span>
              <span class="conv-time">{{ shortTime(c.lastTime) }}</span>
            </div>
            <div class="conv-last">{{ c.lastMessage }}</div>
          </div>
        </div>
      </div>
    </aside>

    <!-- 右侧聊天会话区 -->
    <section class="chat-room-pane">
      <div v-if="!activePeer" class="empty-room">
        <div class="empty-icon">💌</div>
        <div>点击左侧消息或「+ 发起聊天」开启会话</div>
      </div>

      <template v-else>
        <header class="room-head">
          <button class="mobile-back-btn" @click="mobileInRoom = false" aria-label="返回会话列表">
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M15 18l-6-6 6-6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
          <img :src="activePeer.avatarUrl" class="room-av" alt="peer" />
          <span class="room-nick">{{ activePeer.nickname }}</span>
        </header>

        <div ref="msgListEl" class="room-messages">
          <div v-if="messages.length === 0" class="empty-chat-hint">打个招呼吧，你们已经可以开始私信聊天啦～</div>
          <div
            v-for="m in messages"
            :key="m.id"
            class="msg-row"
            :class="{ mine: m.senderId === auth.user?.id }"
          >
            <img
              v-if="m.senderId !== auth.user?.id"
              :src="activePeer.avatarUrl"
              class="bubble-av"
              alt="peer"
            />
            <div class="bubble-wrap">
              <div class="bubble">{{ m.content }}</div>
              <div class="bubble-time">{{ shortTime(m.createdAt) }}</div>
            </div>
            <img
              v-if="m.senderId === auth.user?.id"
              :src="auth.user?.avatarUrl"
              class="bubble-av"
              alt="me"
            />
          </div>
        </div>

        <footer class="room-composer">
          <input
            v-model="draft"
            class="chat-input"
            placeholder="输入私信内容，按 Enter 发送..."
            @keyup.enter="send"
          />
          <button class="send-pill" :disabled="!draft.trim()" @click="send">发送</button>
        </footer>
      </template>
    </section>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const auth = useAuthStore()
const conversations = ref<any[]>([])
const contacts = ref<any[]>([])
const activePeer = ref<{ id: number; nickname: string; avatarUrl: string } | null>(null)
const mobileInRoom = ref(false)
const messages = ref<any[]>([])
const draft = ref('')
const msgListEl = ref<HTMLElement | null>(null)
let timer: number | null = null

function shortTime(t: string) {
  return t ? t.replace('T', ' ').slice(5, 16) : ''
}

async function scrollToBottom() {
  await nextTick()
  if (msgListEl.value) {
    msgListEl.value.scrollTop = msgListEl.value.scrollHeight
  }
}

async function loadConversations() {
  conversations.value = (await http.get('/messages/conversations')) as any[]
}

async function loadMessages(shouldScroll = false) {
  if (!activePeer.value) return
  const prevLen = messages.value.length
  messages.value = (await http.get(`/messages/${activePeer.value.id}`)) as any[]
  if (shouldScroll || messages.value.length > prevLen) {
    scrollToBottom()
  }
}

async function selectPeer(peer: { id: number; nickname: string; avatarUrl: string }, openRoomOnMobile = true) {
  activePeer.value = peer
  if (openRoomOnMobile) {
    mobileInRoom.value = true
  }
  await loadMessages(true)
  await loadConversations()
}

async function startChatWith(u: any) {
  await selectPeer({ id: u.id, nickname: u.nickname, avatarUrl: u.avatarUrl })
}

async function send() {
  if (!activePeer.value || !draft.value.trim()) return
  const content = draft.value.trim()
  draft.value = ''
  await http.post(`/messages/${activePeer.value.id}`, { content })
  await loadMessages(true)
  await loadConversations()
}

onMounted(async () => {
  contacts.value = (await http.get('/messages/contacts')) as any[]
  await loadConversations()

  const qPeerId = Number(route.query.peerId)
  if (qPeerId) {
    const found = contacts.value.find((c) => c.id === qPeerId)
    if (found) {
      await startChatWith(found)
    }
  } else if (conversations.value.length > 0) {
    const first = conversations.value[0]
    await selectPeer({ id: first.peerId, nickname: first.peerNickname, avatarUrl: first.peerAvatar }, false)
  }

  timer = window.setInterval(async () => {
    await loadConversations()
    if (activePeer.value) {
      await loadMessages(false)
    }
  }, 3000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.chat-shell {
  display: grid;
  grid-template-columns: 300px 1fr;
  height: calc(100vh - 48px);
  border: 1px solid var(--xhs-border);
  border-radius: 16px;
  overflow: hidden;
  background: var(--xhs-sidebar-bg);
}

.chat-list-pane {
  border-right: 1px solid var(--xhs-border);
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.pane-head {
  height: 58px;
  padding: 0 18px;
  border-bottom: 1px solid var(--xhs-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.pane-head h3 {
  font-size: 16px;
  font-weight: 700;
  color: var(--xhs-text);
}

.new-chat-btn {
  border: 1px solid var(--xhs-border);
  background: var(--xhs-surface);
  color: var(--xhs-text-secondary);
  font-size: 12px;
  padding: 5px 12px;
  border-radius: 999px;
  cursor: pointer;
}

.new-chat-btn:hover {
  color: var(--xhs-red);
  border-color: var(--xhs-red);
}

.contact-picker { display: flex; flex-direction: column; gap: 6px; }
.picker-title { font-size: 12px; color: var(--xhs-muted); margin-bottom: 4px; }
.contact-item {
  display: flex; align-items: center; gap: 10px; padding: 8px 10px;
  border-radius: 10px; cursor: pointer; font-size: 14px;
}
.contact-item:hover { background: var(--xhs-surface); }
.c-av { width: 28px; height: 28px; border-radius: 50%; }

.conv-scroll { flex: 1; overflow-y: auto; padding: 8px; }
.conv-item {
  display: flex; align-items: center; gap: 12px; padding: 12px;
  border-radius: 12px; cursor: pointer; transition: background 0.15s;
}
.conv-item:hover, .conv-item.active { background: var(--xhs-surface); }
.av-wrap { position: relative; flex-shrink: 0; }
.conv-av { width: 42px; height: 42px; border-radius: 50%; background: var(--xhs-surface); }
.conv-dot {
  position: absolute; top: -3px; right: -3px; min-width: 17px; height: 17px; padding: 0 4px;
  border-radius: 999px; background: var(--xhs-red); color: #fff; font-size: 10px; font-weight: 700;
  display: inline-flex; align-items: center; justify-content: center;
}
.conv-meta { flex: 1; min-width: 0; }
.conv-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.conv-nick { font-size: 14px; font-weight: 600; color: var(--xhs-text); }
.conv-time { font-size: 11px; color: var(--xhs-muted); }
.conv-last { font-size: 12px; color: var(--xhs-muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.chat-room-pane { display: flex; flex-direction: column; min-height: 0; background: var(--xhs-bg); }
.empty-side, .empty-room {
  flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 10px; color: var(--xhs-muted); font-size: 14px;
}
.empty-icon { font-size: 40px; opacity: 0.6; }

.room-head {
  height: 58px; padding: 0 22px; border-bottom: 1px solid var(--xhs-border);
  display: flex; align-items: center; gap: 10px; background: var(--xhs-sidebar-bg);
}
.room-av { width: 32px; height: 32px; border-radius: 50%; }
.room-nick { font-size: 15px; font-weight: 600; color: var(--xhs-text); }

.room-messages { flex: 1; overflow-y: auto; padding: 20px 24px; display: flex; flex-direction: column; gap: 16px; }
.empty-chat-hint { text-align: center; font-size: 13px; color: var(--xhs-muted); margin-top: 24px; }
.msg-row { display: flex; align-items: flex-start; gap: 10px; }
.msg-row.mine { justify-content: flex-end; }
.bubble-av { width: 34px; height: 34px; border-radius: 50%; flex-shrink: 0; }
.bubble-wrap { max-width: 68%; display: flex; flex-direction: column; }
.msg-row.mine .bubble-wrap { align-items: flex-end; }
.bubble {
  padding: 10px 15px; border-radius: 16px; font-size: 14px; line-height: 1.55;
  background: var(--xhs-surface); color: var(--xhs-text); word-break: break-word;
}
.msg-row.mine .bubble { background: var(--xhs-red); color: #fff; }
.bubble-time { font-size: 11px; color: var(--xhs-muted); margin-top: 4px; padding: 0 4px; }

.room-composer {
  padding: 14px 20px; border-top: 1px solid var(--xhs-border);
  display: flex; gap: 10px; align-items: center; background: var(--xhs-sidebar-bg);
}
.chat-input {
  flex: 1; height: 40px; border: 1px solid var(--xhs-border); border-radius: 999px;
  padding: 0 18px; background: var(--xhs-surface); color: var(--xhs-text);
  font-size: 14px; outline: none;
}
.send-pill {
  height: 40px; padding: 0 24px; border: none; border-radius: 999px;
  background: var(--xhs-red); color: #fff; font-size: 14px; font-weight: 600; cursor: pointer;
}
.send-pill:disabled { opacity: 0.45; cursor: not-allowed; }

.mobile-back-btn {
  display: none;
  border: none;
  background: transparent;
  color: var(--xhs-text);
  width: 32px;
  height: 32px;
  border-radius: 50%;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

@media (max-width: 768px) {
  .chat-shell {
    grid-template-columns: 1fr;
    height: calc(100dvh - 52px - 66px - env(safe-area-inset-bottom, 0px));
    border-radius: 12px;
  }

  .chat-room-pane {
    display: none;
  }

  .chat-shell.mobile-in-room .chat-list-pane {
    display: none;
  }

  .chat-shell.mobile-in-room .chat-room-pane {
    display: flex;
  }

  .mobile-back-btn {
    display: inline-flex;
  }

  .room-head {
    padding: 0 12px;
  }

  .room-messages {
    padding: 14px 12px;
  }

  .bubble-wrap {
    max-width: 78%;
  }

  .room-composer {
    padding: 10px 12px;
  }

  .send-pill {
    padding: 0 18px;
  }
}
</style>
