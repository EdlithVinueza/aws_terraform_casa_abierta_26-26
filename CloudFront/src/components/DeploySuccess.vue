<template>
  <div class="success-card glass-panel">
    <!-- Icono de Check Animado -->
    <div class="success-icon-wrapper">
      <div class="success-icon-circle text-neon-green">
        <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke-width="2.5" stroke="currentColor" class="w-12 h-12 check-svg">
          <path stroke-linecap="round" stroke-linejoin="round" d="M4.5 12.75l6 6 9-13.5" />
        </svg>
      </div>
      <div class="glow-effect"></div>
    </div>

    <!-- Título y descripción -->
    <div class="success-header">
      <h2 class="text-neon-green">¡Despliegue Exitoso!</h2>
      <p>Tu página web ya está activa en la infraestructura de AWS</p>
    </div>

    <!-- Información de URL y QR Code -->
    <div class="url-qr-container">
      <div class="qr-block">
        <qrcode-vue :value="cleanUrl" :size="130" level="H" background="#ffffff" foreground="#0b0f19" class="qr-code" />
        <span class="qr-label">¡Escanea para abrir en tu celular! 📱</span>
      </div>

      <div class="url-block">
        <span class="url-title">Enlace de Acceso</span>
        <div class="url-display-wrapper">
          <a :href="cleanUrl" target="_blank" class="public-url text-neon-cyan">
            {{ cleanUrl }}
          </a>
          <button @click="copyToClipboard" class="btn-copy">
            {{ copied ? '¡Copiado!' : 'Copiar' }}
          </button>
        </div>
        <div class="inf-details">
          <div><span class="lbl">Tipo:</span> <span class="val">{{ deployment.deployType.toUpperCase() }}</span></div>
          <div><span class="lbl">Región:</span> <span class="val">us-east-1</span></div>
          <div v-if="deployment.bucketName"><span class="lbl">Bucket S3:</span> <span class="val">{{ deployment.bucketName }}</span></div>
        </div>
      </div>
    </div>

    <!-- Cuenta Regresiva de TTL -->
    <div class="ttl-countdown-panel">
      <div class="ttl-header">
        <span>⏰ Tiempo restante de vida:</span>
        <span class="countdown-timer text-neon-purple">{{ formattedTime }}</span>
      </div>
      <div class="ttl-bar-container">
        <div class="ttl-bar-fill" :style="{ width: ttlPercentage + '%' }"></div>
      </div>
      <p class="ttl-warning">
        Por políticas de presupuesto de la Casa Abierta, tu servidor se auto-destruirá automáticamente al terminar el tiempo.
      </p>
    </div>

    <!-- Botones de Acción -->
    <div class="actions">
      <button @click="$emit('reset')" class="btn-cyber-outline">
        🔄 Desplegar Otra Página
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue';
import QrcodeVue from 'qrcode.vue';

const props = defineProps({
  deployment: {
    type: Object,
    required: true
  }
});

const emit = defineEmits(['reset']);

const copied = ref(false);
const timeLeftSeconds = ref(180); // 3 minutos por defecto (180s)
const totalDuration = ref(180);
let timer = null;

// Asegurar que la URL sea limpia y tenga http/https
const cleanUrl = computed(() => {
  if (!props.deployment.publicUrl) return '';
  let url = props.deployment.publicUrl;
  if (!url.startsWith('http://') && !url.startsWith('https://')) {
    url = 'http://' + url;
  }
  return url;
});

const formattedTime = computed(() => {
  const mins = Math.floor(timeLeftSeconds.value / 60);
  const secs = timeLeftSeconds.value % 60;
  return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
});

const ttlPercentage = computed(() => {
  return (timeLeftSeconds.value / totalDuration.value) * 100;
});

const copyToClipboard = () => {
  navigator.clipboard.writeText(cleanUrl.value);
  copied.value = true;
  setTimeout(() => {
    copied.value = false;
  }, 2000);
};

onMounted(() => {
  // Calcular TTL real en base a expiresAt del backend si existe
  if (props.deployment.expiresAt) {
    const expireTime = new Date(props.deployment.expiresAt).getTime();
    const nowTime = new Date().getTime();
    const difference = Math.floor((expireTime - nowTime) / 1000);
    if (difference > 0) {
      timeLeftSeconds.value = difference;
      totalDuration.value = difference;
    }
  }

  // Lanzar el timer
  timer = setInterval(() => {
    if (timeLeftSeconds.value > 0) {
      timeLeftSeconds.value--;
    } else {
      clearInterval(timer);
      emit('reset'); // Redirigir al selector cuando expire
    }
  }, 1000);
});

onUnmounted(() => {
  if (timer) clearInterval(timer);
});
</script>

<style scoped>
.success-card {
  padding: 40px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 30px;
  max-width: 700px;
  margin: 0 auto;
  text-align: center;
}

.success-icon-wrapper {
  position: relative;
  width: 90px;
  height: 90px;
}

.success-icon-circle {
  width: 90px;
  height: 90px;
  border-radius: 50%;
  border: 3px solid var(--success);
  display: flex;
  justify-content: center;
  align-items: center;
  background: rgba(16, 185, 129, 0.1);
  box-shadow: 0 0 20px rgba(16, 185, 129, 0.4);
}

.check-svg {
  width: 48px;
  height: 48px;
  animation: check-scale 0.5s cubic-bezier(0.175, 0.885, 0.32, 1.275) both;
}

@keyframes check-scale {
  0% { transform: scale(0); opacity: 0; }
  100% { transform: scale(1); opacity: 1; }
}

.glow-effect {
  position: absolute;
  top: 0;
  left: 0;
  width: 90px;
  height: 90px;
  border-radius: 50%;
  box-shadow: 0 0 30px rgba(16, 185, 129, 0.2);
  animation: pulse-glow 2s infinite;
}

@keyframes pulse-glow {
  0%, 100% { transform: scale(1); opacity: 0.5; }
  50% { transform: scale(1.1); opacity: 0.8; }
}

.success-header h2 {
  font-size: 2.2rem;
  font-weight: 800;
  margin-bottom: 8px;
}

.success-header p {
  color: var(--text-secondary);
}

.url-qr-container {
  display: flex;
  gap: 30px;
  align-items: center;
  width: 100%;
  background: rgba(15, 23, 42, 0.4);
  padding: 25px;
  border-radius: 12px;
  border: 1px solid var(--border-glass);
}

@media (max-width: 600px) {
  .url-qr-container {
    flex-direction: column;
  }
}

.qr-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  background: white;
  padding: 15px;
  border-radius: 12px;
  color: #0b0f19;
}

.qr-code {
  display: block;
}

.qr-label {
  font-size: 0.75rem;
  font-weight: 600;
  color: #4b5563;
}

.url-block {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
  text-align: left;
  width: 100%;
}

.url-title {
  font-size: 0.85rem;
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 1px;
}

.url-display-wrapper {
  display: flex;
  width: 100%;
  gap: 10px;
  background: rgba(10, 15, 26, 0.8);
  border: 1px solid var(--border-glass);
  padding: 10px 15px;
  border-radius: 10px;
  align-items: center;
  overflow: hidden;
}

.public-url {
  flex: 1;
  text-decoration: none;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 0.95rem;
}

.btn-copy {
  background: var(--primary);
  border: none;
  color: white;
  padding: 6px 12px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 0.8rem;
  font-weight: 600;
  transition: all 0.3s;
}

.btn-copy:hover {
  background: #4f46e5;
  box-shadow: 0 0 8px var(--primary-glow);
}

.inf-details {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 0.85rem;
  width: 100%;
}

.inf-details .lbl {
  color: var(--text-muted);
  font-weight: 500;
}

.inf-details .val {
  color: var(--text-primary);
  font-family: var(--font-mono);
}

.ttl-countdown-panel {
  width: 100%;
  background: rgba(99, 102, 241, 0.04);
  border: 1px solid rgba(99, 102, 241, 0.15);
  border-radius: 12px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ttl-header {
  display: flex;
  justify-content: space-between;
  font-weight: 600;
  font-size: 1rem;
}

.countdown-timer {
  font-family: var(--font-mono);
  font-size: 1.15rem;
}

.ttl-bar-container {
  height: 8px;
  background: #1e293b;
  border-radius: 4px;
  overflow: hidden;
}

.ttl-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--primary), var(--danger));
  transition: width 1s linear;
}

.ttl-warning {
  font-size: 0.8rem;
  color: var(--text-secondary);
  line-height: 1.4;
}

.actions {
  display: flex;
  gap: 15px;
}
</style>
