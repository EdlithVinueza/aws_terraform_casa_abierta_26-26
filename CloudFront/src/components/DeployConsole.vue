<template>
  <div class="console-wrapper glass-panel">
    <div class="console-header">
      <div class="window-buttons">
        <span class="dot red"></span>
        <span class="dot yellow"></span>
        <span class="dot green"></span>
      </div>
      <div class="console-title text-neon-cyan">
        console_logs :: aws_deployment_engine (ID: {{ deployment.id }})
      </div>
      <div class="status-indicator" :class="deployStatus">
        <span class="pulse-light"></span>
        {{ deployStatus.toUpperCase() }}
      </div>
    </div>

    <!-- Panel de Progreso -->
    <div class="progress-section">
      <div class="progress-label">
        <span>Aprovisionando recursos mediante Terraform...</span>
        <span>{{ progressPercent }}%</span>
      </div>
      <div class="progress-bar-container">
        <div class="progress-bar-fill" :style="{ width: progressPercent + '%' }"></div>
      </div>
    </div>

    <!-- Consola de Salida -->
    <div class="console-output console-font" ref="consoleBox">
      <div v-for="(log, idx) in logs" :key="idx" class="log-line" :class="getLogClass(log)">
        {{ log }}
      </div>
      <div v-if="deployStatus === 'provisioning'" class="blinking-cursor">▒</div>
    </div>

    <div class="console-actions">
      <div class="info-text">
        <span>No cierres esta pestaña. La creación del entorno de red y servidores tarda un momento.</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue';
import axios from 'axios';

const props = defineProps({
  deployment: {
    type: Object,
    required: true
  }
});

const emit = defineEmits(['success', 'failed']);

const logs = ref([]);
const deployStatus = ref('provisioning'); // provisioning, success, failed
const progressPercent = ref(10);
const consoleBox = ref(null);
let eventSource = null;

const getLogClass = (log) => {
  if (log.includes('❌') || log.includes('Error') || log.includes('error') || log.toLowerCase().includes('fail')) {
    return 'log-error';
  }
  if (log.includes('🎉') || log.includes('exito') || log.includes('success')) {
    return 'log-success';
  }
  if (log.startsWith('[CloudLauncher]')) {
    return 'log-system';
  }
  return 'log-normal';
};

const scrollToBottom = () => {
  if (consoleBox.value) {
    consoleBox.value.scrollTop = consoleBox.value.scrollHeight;
  }
};

const connectSSE = () => {
  logs.value.push("[System] Iniciando conexión con el motor de infraestructura...");
  
  eventSource = new EventSource(`/api/deployments/${props.deployment.id}/logs`);
  
  eventSource.onmessage = (event) => {
    const line = event.data;
    logs.value.push(line);
    if (logs.value.length > 200) {
      logs.value.shift();
    }
    
    // Simulación inteligente de porcentaje de progreso
    if (line.includes('init')) {
      progressPercent.value = 25;
    } else if (line.includes('apply')) {
      progressPercent.value = 50;
    } else if (line.includes('Creating...')) {
      if (progressPercent.value < 80) progressPercent.value += 5;
    } else if (line.includes('Creation complete')) {
      if (progressPercent.value < 90) progressPercent.value += 3;
    }

    if (line.includes('Despliegue de infraestructura completado con exito!')) {
      deployStatus.value = 'success';
      progressPercent.value = 100;
    } else if (line.includes('Despliegue fallido') || line.includes('Error en terraform')) {
      deployStatus.value = 'failed';
    }
    
    nextTick(() => {
      scrollToBottom();
    });
  };

  eventSource.onerror = (error) => {
    // SSE termina de forma natural y el servidor cierra la conexion
    eventSource.close();
    
    setTimeout(async () => {
      try {
        // Verificar el estado final llamando al backend
        const response = await axios.get(`/api/deployments/${props.deployment.id}`);
        const finalDeploy = response.data;
        
        if (finalDeploy.status === 'ACTIVE' || deployStatus.value === 'success') {
          emit('success', finalDeploy);
        } else {
          emit('failed', 'Hubo un error aprovisionando los recursos de AWS. Revisa la consola.');
        }
      } catch (err) {
        emit('failed', 'La conexión con el backend se interrumpió de forma inesperada.');
      }
    }, 1500);
  };
};

onMounted(() => {
  connectSSE();
});

onUnmounted(() => {
  if (eventSource) {
    eventSource.close();
  }
});
</script>

<style scoped>
.console-wrapper {
  background: #05070c;
  border-color: #1e293b;
  border-radius: 12px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  height: 550px;
}

.console-header {
  background: #0f172a;
  padding: 12px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #1e293b;
}

.window-buttons {
  display: flex;
  gap: 8px;
}

.dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  display: inline-block;
}

.dot.red { background: #ef4444; }
.dot.yellow { background: #f59e0b; }
.dot.green { background: #10b981; }

.console-title {
  font-family: var(--font-mono);
  font-size: 0.85rem;
}

.status-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-mono);
  font-size: 0.75rem;
  padding: 4px 10px;
  border-radius: 4px;
}

.status-indicator.provisioning {
  background: rgba(245, 158, 11, 0.1);
  color: var(--warning);
}

.status-indicator.success {
  background: rgba(16, 185, 129, 0.1);
  color: var(--success);
}

.status-indicator.failed {
  background: rgba(239, 68, 68, 0.1);
  color: var(--danger);
}

.pulse-light {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background-color: currentColor;
  display: inline-block;
  animation: pulse-glow 1.5s infinite;
}

@keyframes pulse-glow {
  0% { opacity: 0.4; }
  50% { opacity: 1; }
  100% { opacity: 0.4; }
}

.progress-section {
  padding: 15px 20px;
  background: #0a0f1d;
  border-bottom: 1px solid #1e293b;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.progress-label {
  display: flex;
  justify-content: space-between;
  font-size: 0.85rem;
  color: var(--text-secondary);
}

.progress-bar-container {
  height: 6px;
  background: #1e293b;
  border-radius: 3px;
  overflow: hidden;
}

.progress-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--primary), var(--secondary));
  transition: width 0.4s ease;
  box-shadow: 0 0 10px var(--secondary-glow);
}

.console-output {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
  font-size: 0.9rem;
  display: flex;
  flex-direction: column;
  gap: 6px;
  color: #e2e8f0;
  line-height: 1.4;
}

.log-line {
  white-space: pre-wrap;
  word-break: break-all;
}

.log-error {
  color: #f87171;
}

.log-success {
  color: #34d399;
  font-weight: 600;
}

.log-system {
  color: #a78bfa;
  font-weight: 500;
}

.log-normal {
  color: #cbd5e1;
}

.blinking-cursor {
  display: inline-block;
  color: var(--secondary);
  animation: cursor-blink 1s infinite;
}

@keyframes cursor-blink {
  0%, 49% { opacity: 0; }
  50%, 100% { opacity: 1; }
}

.console-actions {
  padding: 12px 20px;
  background: #090d16;
  border-top: 1px solid #1e293b;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.info-text {
  font-size: 0.8rem;
  color: var(--text-muted);
}
</style>
