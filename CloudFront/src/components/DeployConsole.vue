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

<script>
import { nextTick } from 'vue';
import axios from 'axios';

export default {
  props: {
    deployment: {
      type: Object,
      required: true
    }
  },
  emits: ['success', 'failed'],
  data() {
    return {
      logs: [],
      deployStatus: 'provisioning',
      progressPercent: 10,
      eventSource: null
    };
  },
  methods: {
    getLogClass(log) {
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
    },
    scrollToBottom() {
      if (this.$refs.consoleBox) {
        this.$refs.consoleBox.scrollTop = this.$refs.consoleBox.scrollHeight;
      }
    },
    connectSSE() {
      this.logs.push("[System] Iniciando conexión con el motor de infraestructura...");
      
      this.eventSource = new EventSource(`/api/deployments/${this.deployment.id}/logs`);
      
      this.eventSource.onmessage = (event) => {
        const line = event.data;
        this.logs.push(line);
        if (this.logs.length > 200) {
          this.logs.shift();
        }
        
        if (line.includes('init')) {
          this.progressPercent = 25;
        } else if (line.includes('apply')) {
          this.progressPercent = 50;
        } else if (line.includes('Creating...')) {
          if (this.progressPercent < 80) this.progressPercent += 5;
        } else if (line.includes('Creation complete')) {
          if (this.progressPercent < 90) this.progressPercent += 3;
        }

        if (line.includes('Despliegue de infraestructura completado con exito!')) {
          this.deployStatus = 'success';
          this.progressPercent = 100;
        } else if (line.includes('Despliegue fallido') || line.includes('Error en terraform')) {
          this.deployStatus = 'failed';
        }
        
        nextTick(() => {
          this.scrollToBottom();
        });
      };

      this.eventSource.onerror = (error) => {
        this.eventSource.close();
        
        setTimeout(async () => {
          try {
            const response = await axios.get(`/api/deployments/${this.deployment.id}`);
            const finalDeploy = response.data;
            
            if (finalDeploy.status === 'ACTIVE' || this.deployStatus === 'success') {
              this.$emit('success', finalDeploy);
            } else {
              this.$emit('failed', 'Hubo un error aprovisionando los recursos de AWS. Revisa la consola.');
            }
          } catch (err) {
            this.$emit('failed', 'La conexión con el backend se interrumpió de forma inesperada.');
          }
        }, 1500);
      };
    }
  },
  mounted() {
    this.connectSSE();
  },
  unmounted() {
    if (this.eventSource) {
      this.eventSource.close();
    }
  }
}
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
