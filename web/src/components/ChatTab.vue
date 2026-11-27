<template>
  <div>
    <div v-if="!ready" class="ph-empty"><PhIcon name="loader-circle" :size="24" class="ph-spin" />Documentul nu e încă gata.</div>
    <v-row v-else>
      <v-col cols="12" md="4">
        <v-btn color="primary" block class="mb-3" :loading="creating" :disabled="creating" @click="newConversation">
          <PhIcon name="plus" class="mr-2" />Conversație nouă
        </v-btn>
        <p v-if="conversations.length === 0" class="ph-muted small">
          Nicio conversație încă. Apasă «Conversație nouă».
        </p>
        <v-card v-else>
          <div v-for="c in conversations" :key="c.id" class="ph-row conv" :class="{ 'conv--on': c.id === selectedId }"
               role="button" tabindex="0" @click="select(c.id)" @keydown.enter="select(c.id)">
            <PhIcon name="message-circle" class="ph-muted" />
            <div class="flex-1-1 min-w-0">
              <div class="ph-row-title" :title="c.title">{{ c.title }}</div>
              <div class="ph-muted ph-mono tiny">{{ formatDate(c.createdAt) }}</div>
            </div>
            <v-btn v-if="c.id === selectedId" icon size="x-small" variant="text" aria-label="Șterge conversația"
                   title="Șterge conversația" @click.stop="askDelete(c)" @keydown.enter.stop>
              <PhIcon name="trash-2" :size="14" />
            </v-btn>
          </div>
        </v-card>
      </v-col>

      <v-col cols="12" md="8">
        <v-alert v-if="error" type="error" class="mb-3">{{ error }}</v-alert>
        <div v-if="!selectedId" class="ph-empty"><PhIcon name="message-circle" :size="24" />Alege sau începe o conversație.</div>
        <v-card v-else class="pa-4">
          <div class="messages mb-3">
            <div v-for="m in messages" :key="m.id" class="d-flex mb-3" :class="m.role === 'USER' ? 'justify-end' : 'justify-start'">
              <div class="bubble" :class="m.role === 'USER' ? 'bubble--me' : 'bubble--ai'">
                <div class="message-text">{{ m.content }}</div>
                <div class="tiny ph-mono mt-1 when">{{ formatDate(m.createdAt) }}</div>
              </div>
            </div>
            <p v-if="waitingFor === selectedId" class="ph-muted d-flex align-center ga-2">
              <PhIcon name="loader-circle" :size="14" class="ph-spin" />AI-ul scrie…
            </p>
          </div>
          <div class="composer">
            <v-textarea v-model="question" label="Întreabă ceva despre document" counter="2000" maxlength="2000"
                        rows="2" auto-grow hide-details="auto" />
            <v-btn icon color="primary" class="send" :loading="sending" :disabled="!canSend" aria-label="Trimite"
                   title="Trimite" @click="send">
              <PhIcon name="arrow-up" :size="18" />
            </v-btn>
          </div>
        </v-card>
      </v-col>
    </v-row>

    <ConfirmDialog v-model="confirmOpen" title="Ștergi conversația?" :text="confirmText" @confirm="remove" />
  </div>
</template>

<script>
import { ask, createConversation, deleteConversation, errorMessage, getConversation, getConversations } from '../api.js'
import { formatDate } from '../format.js'
import * as ws from '../ws.js'
import ConfirmDialog from './ConfirmDialog.vue'
import PhIcon from './PhIcon.vue'

// Chat-ul: intrebarea pleaca pe REST (202), raspunsul AI vine pe alt drum, pe WebSocket (CHAT_REPLY).
export default {
  name: 'ChatTab',
  components: { ConfirmDialog, PhIcon },
  props: {
    documentId: { type: Number, required: true },
    ready: { type: Boolean, default: false }
  },
  data () {
    return {
      conversations: [],
      selectedId: null,
      messages: [],
      question: '',
      sending: false,
      creating: false,
      waitingFor: null,
      error: '',
      confirmOpen: false,
      toDelete: null,
      unsubscribe: null
    }
  },
  computed: {
    canSend () {
      return this.question.trim().length > 0 && !this.sending && this.waitingFor === null
    },
    confirmText () {
      return this.toDelete ? `Ștergi conversația „${this.toDelete.title}”?` : ''
    }
  },
  watch: {
    ready (value) {
      if (value) {
        this.loadConversations()
      }
    }
  },
  mounted () {
    if (this.ready) {
      this.loadConversations()
    }
    this.unsubscribe = ws.subscribe(event => this.onEvent(event))
  },
  unmounted () {
    this.unsubscribe()
  },
  methods: {
    formatDate,
    async loadConversations () {
      try {
        this.conversations = await getConversations(this.documentId)
      } catch (err) {
        this.error = errorMessage(err)
      }
    },
    async select (id) {
      this.selectedId = id
      this.error = ''
      try {
        const conversation = await getConversation(id)
        if (this.selectedId === id) {
          this.messages = conversation.messages
        }
      } catch (err) {
        this.error = errorMessage(err)
      }
    },
    async newConversation () {
      this.creating = true
      try {
        const conversation = await createConversation(this.documentId)
        this.conversations.unshift(conversation)
        await this.select(conversation.id)
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.creating = false
      }
    },
    async send () {
      if (!this.canSend) {
        return
      }
      this.sending = true
      this.error = ''
      const conversationId = this.selectedId
      try {
        const message = await ask(conversationId, this.question.trim())
        this.question = ''
        if (this.selectedId === conversationId) {
          this.messages.push(message)
        }
        // Raspunsul poate fi venit deja pe WebSocket, inaintea raspunsului la POST.
        if (!this.repliedEarly) {
          this.waitingFor = conversationId
        }
        this.repliedEarly = false
      } catch (err) {
        this.error = errorMessage(err)
      } finally {
        this.sending = false
      }
    },
    // Fiecare eveniment e verificat dupa conversationId: raspunsul altei conversatii nu apare aici.
    onEvent (event) {
      if (event.type === 'SOCKET_OPEN' && this.selectedId) {
        this.waitingFor = null
        this.select(this.selectedId)
        return
      }
      if (event.type !== 'CHAT_REPLY' && event.type !== 'CHAT_FAILED') {
        return
      }
      const conversationId = event.data?.conversationId
      if (this.sending && conversationId === this.selectedId) {
        this.repliedEarly = true
      }
      if (conversationId === this.waitingFor) {
        this.waitingFor = null
      }
      if (conversationId !== this.selectedId) {
        return
      }
      if (event.type === 'CHAT_REPLY') {
        const message = event.data.message
        if (!this.messages.some(m => m.id === message.id)) {
          this.messages.push(message)
        }
      } else {
        this.error = 'AI-ul n-a răspuns, scrie din nou.'
      }
    },
    askDelete (conversation) {
      this.toDelete = conversation
      this.confirmOpen = true
    },
    async remove () {
      try {
        await deleteConversation(this.toDelete.id)
        if (this.selectedId === this.toDelete.id) {
          this.selectedId = null
          this.messages = []
        }
        await this.loadConversations()
      } catch (err) {
        this.error = errorMessage(err)
      }
    }
  }
}
</script>

<style scoped>
.messages {
  max-height: 420px;
  overflow-y: auto;
}
.bubble {
  max-width: 80%;
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.55;
}
/* Mesajele tale pe negru, ale AI-ului pe alb cu margine (spec design §7.2). */
.bubble--me {
  background: var(--ph-text);
  color: #FFFFFF;
  border-bottom-right-radius: 4px;
}
.bubble--ai {
  background: var(--ph-surface);
  border: 1px solid var(--ph-border);
  border-bottom-left-radius: 4px;
}
.bubble--me .when { color: rgba(255, 255, 255, .7); }
.bubble--ai .when { color: var(--ph-muted); }
.message-text {
  white-space: pre-wrap;
}
.composer { display: flex; align-items: flex-start; gap: 10px; }
.composer .v-textarea { flex: 1; }
.send { margin-top: 6px; }
.conv { cursor: pointer; padding: 10px 12px; }
.conv:hover { background: var(--ph-subtle); }
.conv--on { background: var(--ph-subtle); }
.small { font-size: 13px; }
.tiny { font-size: 11.5px; }
.min-w-0 { min-width: 0; }
</style>
