<template>
  <div
    class="web-service-shell"
    :class="{ 'has-web-service-background': Boolean(clientBackground.imageUrl) }"
    :style="backgroundStyle"
  >
    <div class="web-service-background-layer"></div>
    <div class="web-service-background-dim"></div>
    <div class="web-service-content">
      <WebAppShell><router-view /></WebAppShell>
    </div>
    <el-dialog
      :model-value="pairingRequired"
      :title="`Ghép đôi với ${serviceName}`"
      width="min(92vw, 420px)"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="false"
    >
      <p>Nhập mã 6 số đang hiển thị trong app để dùng dịch vụ web online.</p>
      <el-input
        v-model="pairingCode"
        inputmode="numeric"
        maxlength="7"
        placeholder="Mã ghép đôi"
        :disabled="retryAfterSeconds > 0"
        @keyup.enter="submitPairingCode"
      />
      <p v-if="pairingError" class="pairing-error">{{ pairingError }}</p>
      <p v-if="retryAfterSeconds > 0" class="pairing-error">
        Vui lòng thử lại sau {{ retryAfterSeconds }} giây.
      </p>
      <template #footer>
        <el-button
          type="primary"
          :loading="pairingBusy"
          :disabled="retryAfterSeconds > 0"
          @click="submitPairingCode"
        >
          {{ retryAfterSeconds > 0 ? `Chờ ${retryAfterSeconds}s` : 'Đồng ý' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import type { CSSProperties } from 'vue'
import {
  computed,
  onBeforeUnmount,
  onMounted,
  ref,
} from 'vue'
import {
  exchangeWebServicePairingCode,
  getWebServiceInstance,
  getWebServiceSession,
} from '@/api/webService'
import {
  WEB_SESSION_INVALID_EVENT,
  clearWebSessionToken,
  getWebSessionToken,
} from '@/api/webSession'
import { useWebServiceStore } from '@/store'
import WebAppShell from '@/components/WebAppShell.vue'
import {
  clientBackground,
  initializeClientBackground,
} from '@/utils/clientPreferences'
import '@/assets/web-service.css'

const webServiceStore = useWebServiceStore()
const pairingRequired = ref(false)
const pairingCode = ref('')
const pairingError = ref('')
const pairingBusy = ref(false)
const retryAfterSeconds = ref(0)
let retryTimer: number | null = null
const serviceName = computed(() => webServiceStore.instance?.serviceName || webServiceStore.instance?.appName || 'DrDucBook')

const backgroundStyle = computed<CSSProperties>(() => ({
  '--web-service-background-image': clientBackground.imageUrl
    ? `url("${clientBackground.imageUrl}")`
    : 'none',
  '--web-service-background-fit': clientBackground.preference.fit,
  '--web-service-background-position': clientBackground.preference.position,
  '--web-service-background-dim': `${clientBackground.preference.dim}`,
  '--web-service-background-blur': `${clientBackground.preference.blur}px`,
}))

const stopRetryTimer = () => {
  if (retryTimer !== null) {
    window.clearInterval(retryTimer)
    retryTimer = null
  }
}

const startRetryCountdown = (seconds: number) => {
  stopRetryTimer()
  retryAfterSeconds.value = Math.max(1, Math.ceil(seconds))
  retryTimer = window.setInterval(() => {
    if (retryAfterSeconds.value <= 1) {
      retryAfterSeconds.value = 0
      stopRetryTimer()
    } else {
      retryAfterSeconds.value -= 1
    }
  }, 1000)
}

const handleSessionInvalid = () => {
  pairingError.value = 'Phiên kết nối đã hết hạn. Vui lòng ghép đôi lại.'
  pairingRequired.value = true
}

const submitPairingCode = async () => {
  if (retryAfterSeconds.value > 0) return
  pairingBusy.value = true
  pairingError.value = ''
  try {
    await exchangeWebServicePairingCode(pairingCode.value)
    location.reload()
  } catch (err: unknown) {
    const response = (err as { response?: { status?: number; headers?: Record<string, string> } })?.response
    if (response?.status === 429) {
      const header = response.headers?.['retry-after'] || response.headers?.['Retry-After']
      const parsed = Number.parseInt(String(header || '60'), 10)
      const waitSeconds = Number.isFinite(parsed) && parsed > 0 ? parsed : 60
      pairingError.value = 'Bạn đã nhập sai quá nhiều lần (HTTP 429).'
      startRetryCountdown(waitSeconds)
    } else {
      pairingError.value = 'Mã không đúng, đã hết hạn hoặc đã được sử dụng.'
    }
  } finally {
    pairingBusy.value = false
  }
}

onMounted(async () => {
  window.addEventListener(WEB_SESSION_INVALID_EVENT, handleSessionInvalid)
  await initializeClientBackground()
  try {
    const instance = await getWebServiceInstance()
    webServiceStore.instance = instance
    if (instance.requiresPairing) {
      if (getWebSessionToken()) {
        try {
          await getWebServiceSession()
        } catch {
          clearWebSessionToken()
        }
      }
      pairingRequired.value = !getWebSessionToken()
      if (pairingRequired.value) return
    }
    if (!webServiceStore.policy) await webServiceStore.loadPolicy()
  } catch {}
})

onBeforeUnmount(() => {
  stopRetryTimer()
  window.removeEventListener(WEB_SESSION_INVALID_EVENT, handleSessionInvalid)
})

</script>

<style scoped>
.pairing-error {
  color: var(--el-color-danger);
}
</style>
