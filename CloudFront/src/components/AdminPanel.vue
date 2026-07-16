<template>
  <div class="admin-wrapper">
    <div class="admin-header glass-panel">
      <div>
        <h2 class="text-neon-cyan">Panel de Control de AWS</h2>
        <p>Monitoreo y administración de recursos de Casa Abierta</p>
      </div>
      
      <button @click="triggerPanicButton" :disabled="panicLoading" class="btn-danger panic-btn">
        🚨 BOTÓN DE PÁNICO (DESTRUIR TODO)
      </button>
    </div>

    <!-- Mensajes de Estado/Acción -->
    <div v-if="message" class="info-banner" :class="messageType">
      {{ message }}
    </div>

    <!-- Lista de Despliegues -->
    <div class="glass-panel table-card">
      <div class="table-header">
        <h3>Recursos en Ejecución</h3>
        <button @click="fetchDeployments" class="btn-refresh">🔄 Actualizar</button>
      </div>

      <div class="table-wrapper">
        <table v-if="deployments.length > 0" class="admin-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Visitante</th>
              <th>Tipo</th>
              <th>Estado</th>
              <th>Página Web (AWS Link)</th>
              <th>Expiración (TTL)</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="d in deployments" :key="d.id" :class="getRowClass(d.status)">
              <td class="console-font">{{ d.id }}</td>
              <td>
                <span class="user-name">{{ d.user?.displayName }}</span>
                <span class="user-email">{{ d.user?.email }}</span>
              </td>
              <td>
                <span class="badge" :class="d.deployType">{{ d.deployType?.toUpperCase() }}</span>
              </td>
              <td>
                <span class="status-dot" :class="d.status?.toLowerCase()"></span>
                <span class="status-text">{{ d.status }}</span>
              </td>
              <td>
                <a v-if="d.publicUrl && d.status === 'ACTIVE'" :href="d.publicUrl" target="_blank" class="web-link text-neon-cyan">
                  {{ truncateUrl(d.publicUrl) }} 🔗
                </a>
                <span v-else class="text-muted">No disponible</span>
              </td>
              <td class="console-font">
                {{ formatTtl(d) }}
              </td>
              <td>
                <button 
                  v-if="['ACTIVE', 'PROVISIONING', 'FAILED_DESTROY'].includes(d.status)"
                  @click="destroySingle(d.id)" 
                  class="btn-destroy"
                  :disabled="destroyingIds.includes(d.id)"
                >
                  {{ destroyingIds.includes(d.id) ? 'Destruyendo...' : 'Destruir' }}
                </button>
                <span v-else class="text-muted">—</span>
              </td>
            </tr>
          </tbody>
        </table>
        
        <div v-else class="no-data">
          📭 No hay registros de despliegues en este momento.
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import axios from 'axios';
import { mapStores } from 'pinia';
import { useAuthStore } from '../stores/auth';

export default {
  data() {
    return {
      deployments: [],
      message: '',
      messageType: '',
      panicLoading: false,
      destroyingIds: [],
      interval: null
    };
  },
  computed: {
    ...mapStores(useAuthStore)
  },
  methods: {
    headers() {
      return {
        headers: {
          'X-User-Id': this.authStore.userId
        }
      };
    },
    getRowClass(status) {
      return {
        'row-active': status === 'ACTIVE',
        'row-destroying': status === 'DESTROYING',
        'row-failed': status === 'FAILED' || status === 'FAILED_DESTROY'
      };
    },
    truncateUrl(url) {
      if (!url) return '';
      return url.length > 35 ? url.substring(0, 35) + '...' : url;
    },
    formatTtl(deploy) {
      if (deploy.status !== 'ACTIVE') return '—';
      if (!deploy.expiresAt) return '10:00';
      
      const expires = new Date(deploy.expiresAt).getTime();
      const now = new Date().getTime();
      const diffSeconds = Math.floor((expires - now) / 1000);
      
      if (diffSeconds <= 0) return 'Expirado';
      
      const mins = Math.floor(diffSeconds / 60);
      const secs = diffSeconds % 60;
      return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
    },
    async fetchDeployments() {
      try {
        const response = await axios.get('/api/admin/deployments', this.headers());
        this.deployments = response.data;
      } catch (err) {
        this.showMessage('Error cargando despliegues de la base de datos.', 'danger');
      }
    },
    async destroySingle(id) {
      this.destroyingIds.push(id);
      try {
        await axios.delete(`/api/deployments/${id}`, this.headers());
        this.showMessage(`Se ha iniciado la destrucción de la infraestructura ID ${id}.`, 'success');
        this.fetchDeployments();
      } catch (err) {
        this.showMessage(`No se pudo destruir la infraestructura ID ${id}.`, 'danger');
      } finally {
        this.destroyingIds = this.destroyingIds.filter(item => item !== id);
      }
    },
    async triggerPanicButton() {
      if (!confirm('¿Estás seguro de que deseas destruir TODOS los despliegues activos en AWS? Esta acción no se puede deshacer.')) {
        return;
      }
      
      this.panicLoading = true;
      try {
        const response = await axios.post('/api/admin/panic', {}, this.headers());
        this.showMessage(response.data, 'success');
        this.fetchDeployments();
      } catch (err) {
        this.showMessage('Error al enviar la solicitud de pánico.', 'danger');
      } finally {
        this.panicLoading = false;
      }
    },
    showMessage(msg, type) {
      this.message = msg;
      this.messageType = type;
      setTimeout(() => {
        this.message = '';
      }, 5000);
    }
  },
  mounted() {
    this.fetchDeployments();
    this.interval = setInterval(() => {
      this.fetchDeployments();
    }, 5000);
  },
  unmounted() {
    if (this.interval) clearInterval(this.interval);
  }
}
</script>

<style scoped>
.admin-wrapper {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 30px;
}

.admin-header {
  padding: 25px 30px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.admin-header h2 {
  font-size: 1.8rem;
  font-weight: 800;
}

.admin-header p {
  color: var(--text-secondary);
  font-size: 0.95rem;
  margin-top: 4px;
}

.panic-btn {
  font-weight: 700;
  letter-spacing: 0.5px;
  padding: 14px 28px;
}

.info-banner {
  padding: 15px 25px;
  border-radius: 10px;
  font-size: 0.95rem;
  border: 1px solid;
}

.info-banner.success {
  background: rgba(16, 185, 129, 0.1);
  color: var(--success);
  border-color: rgba(16, 185, 129, 0.2);
}

.info-banner.danger {
  background: rgba(239, 68, 68, 0.1);
  color: var(--danger);
  border-color: rgba(239, 68, 68, 0.2);
}

.table-card {
  padding: 30px;
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.table-header h3 {
  font-size: 1.3rem;
  font-weight: 700;
}

.btn-refresh {
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid var(--border-glass);
  color: var(--text-primary);
  padding: 8px 16px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 0.9rem;
  transition: all 0.3s;
}

.btn-refresh:hover {
  background: rgba(255, 255, 255, 0.1);
}

.table-wrapper {
  overflow-x: auto;
  border-radius: 8px;
  border: 1px solid var(--border-glass);
}

.admin-table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
  font-size: 0.9rem;
}

.admin-table th {
  background: rgba(15, 23, 42, 0.8);
  padding: 14px 20px;
  font-weight: 600;
  color: var(--text-secondary);
  border-bottom: 1px solid var(--border-glass);
}

.admin-table td {
  padding: 14px 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
  vertical-align: middle;
}

/* Colores de Fila según estado */
.admin-table tr.row-active td {
  background: rgba(16, 185, 129, 0.02);
}
.admin-table tr.row-destroying td {
  background: rgba(245, 158, 11, 0.02);
  color: var(--text-secondary);
}
.admin-table tr.row-failed td {
  background: rgba(239, 68, 68, 0.02);
}

.user-name {
  display: block;
  font-weight: 600;
}

.user-email {
  display: block;
  font-size: 0.75rem;
  color: var(--text-muted);
}

.badge {
  font-size: 0.75rem;
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 600;
}

.badge.s3 {
  background: rgba(6, 182, 212, 0.1);
  color: var(--secondary);
}

.badge.ec2 {
  background: rgba(99, 102, 241, 0.1);
  color: var(--primary);
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
  margin-right: 8px;
}

.status-dot.active { background: var(--success); box-shadow: 0 0 8px var(--success); }
.status-dot.provisioning { background: var(--warning); box-shadow: 0 0 8px var(--warning); }
.status-dot.destroying { background: var(--warning); }
.status-dot.destroyed { background: var(--text-muted); }
.status-dot.failed { background: var(--danger); box-shadow: 0 0 8px var(--danger); }
.status-dot.failed_destroy { background: var(--danger); }

.status-text {
  font-size: 0.85rem;
  font-weight: 500;
  text-transform: capitalize;
}

.web-link {
  text-decoration: none;
  font-weight: 500;
  word-break: break-all;
}

.btn-destroy {
  background: transparent;
  border: 1px solid var(--danger);
  color: #f87171;
  padding: 6px 12px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 0.8rem;
  font-weight: 600;
  transition: all 0.3s;
}

.btn-destroy:hover {
  background: rgba(239, 68, 68, 0.1);
  box-shadow: 0 0 8px var(--danger-glow);
}

.btn-destroy:disabled {
  border-color: var(--text-muted);
  color: var(--text-muted);
  cursor: not-allowed;
  background: transparent;
}

.no-data {
  text-align: center;
  padding: 40px;
  color: var(--text-secondary);
}
</style>
