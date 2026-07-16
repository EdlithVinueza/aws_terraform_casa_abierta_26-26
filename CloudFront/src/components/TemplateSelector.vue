<template>
  <div class="workspace-wrapper">
    <!-- PASO 1: SELECCIONAR PLANTILLA O CONFIGURACION -->
    <div v-if="currentStep === 'SELECTING'" class="selection-container">
      <div class="header-desc">
        <h2 class="text-neon-cyan">Crea tu Servidor en AWS</h2>
        <p>Selecciona la infraestructura y elige una plantilla interactiva para desplegar en tiempo real</p>
      </div>

      <div class="config-sections">
        <!-- 1. SELECCION DE INFRAESTRUCTURA -->
        <div class="section-card glass-panel">
          <h3 class="section-title text-neon-purple">1. Tipo de Servidor (AWS)</h3>
          <div class="infra-options">
            <!-- Opción S3 -->
            <div 
              class="infra-card" 
              :class="{ active: deployType === 's3' }"
              @click="deployType = 's3'"
            >
              <span class="infra-icon">🪣</span>
              <div class="infra-details">
                <span class="infra-name">AWS S3 Static Web</span>
                <span class="infra-desc">Aprovisionamiento ultra rápido (~30s). Perfecto para sitios estáticos de alto rendimiento.</span>
                <span class="speed-badge s3">RÁPIDO</span>
              </div>
            </div>

            <!-- Opción EC2 -->
            <div 
              class="infra-card" 
              :class="{ active: deployType === 'ec2' }"
              @click="deployType = 'ec2'"
            >
              <span class="infra-icon">🖥️</span>
              <div class="infra-details">
                <span class="infra-name">AWS EC2 Server</span>
                <span class="infra-desc">Lanza una máquina virtual (~2 min) con Amazon Linux y un servidor Nginx configurado.</span>
                <span class="speed-badge ec2">SERVIDOR COMPLETO</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 2. SELECCION DE PLANTILLA CON VISTA PREVIA -->
        <div class="section-card glass-panel">
          <h3 class="section-title text-neon-purple">2. Elige tu Sitio Web</h3>
          
          <div class="templates-grid">
            <!-- Recorrer Plantillas Prediseñadas -->
            <div 
              v-for="temp in predefinedTemplates" 
              :key="temp.id"
              class="template-preview-card"
              :class="{ active: selectedTemplateId === temp.id }"
              @click="selectTemplate(temp)"
            >
              <div class="preview-img-wrapper">
                <img :src="temp.imageUrl" :alt="temp.name" class="preview-img" />
                <div class="preview-overlay">
                  <span class="view-btn">Seleccionar</span>
                </div>
              </div>
              <div class="template-info">
                <div class="title-row">
                  <span class="template-name">{{ temp.name }}</span>
                  <span class="tag-badge">Listo</span>
                </div>
                <p class="template-desc">{{ temp.description }}</p>
              </div>
            </div>

            <!-- Opción de Repositorio Propio -->
            <div 
              class="template-preview-card custom-git-card"
              :class="{ active: selectedTemplateId === 'custom-git' }"
              @click="selectCustomGit"
            >
              <div class="git-icon-wrapper">
                <span class="git-icon">🐙</span>
                <span class="git-title">Tu propio repositorio de GitHub</span>
                <p class="git-desc">Pega el enlace de tu repositorio público y la nube lo compilará.</p>
              </div>
            </div>
          </div>

          <!-- Formulario para ingresar GitHub URL si elige custom -->
          <div v-if="selectedTemplateId === 'custom-git'" class="custom-url-form">
            <label for="custom-url">Enlace público de GitHub</label>
            <input 
              type="url" 
              id="custom-url" 
              v-model="customGithubUrl" 
              placeholder="https://github.com/tu-usuario/mi-sitio-estatico"
              class="input-cyber"
              required
            />
            <span class="form-hint">El repositorio debe ser público y tener un archivo <strong>index.html</strong> en la raíz.</span>
          </div>
        </div>
      </div>

      <!-- Botón de Despliegue -->
      <div class="actions-bar">
        <button 
          @click="startDeployment" 
          :disabled="isDeployBtnDisabled || isLoading" 
          class="btn-cyber btn-large"
        >
          {{ isLoading ? '⏳ Lanzando instancia...' : '⚡ Desplegar en la Nube' }}
        </button>
      </div>

      <div v-if="error" class="error-banner">
        ⚠️ {{ error }}
      </div>
    </div>

    <!-- PASO 2: CONSOLA DE TERRAFORM EN TIEMPO REAL -->
    <DeployConsole 
      v-if="currentStep === 'DEPLOYING'" 
      :deployment="activeDeployment" 
      @success="handleDeploySuccess"
      @failed="handleDeployFailed"
    />

    <!-- PASO 3: DESPLIEGUE EXITOSO -->
    <DeploySuccess 
      v-if="currentStep === 'SUCCESS'" 
      :deployment="activeDeployment"
      @reset="resetSelection"
    />
  </div>
</template>

<script>
import { mapStores } from 'pinia';
import { useAuthStore } from '../stores/auth';
import axios from 'axios';
import DeployConsole from './DeployConsole.vue';
import DeploySuccess from './DeploySuccess.vue';

export default {
  components: {
    DeployConsole,
    DeploySuccess
  },
  data() {
    return {
      currentStep: 'SELECTING', // SELECTING, DEPLOYING, SUCCESS
      deployType: 's3', // s3, ec2
      isLoading: false,
      selectedTemplateId: '', // portfolio, landing, agency, custom-git
      customGithubUrl: '',
      error: '',
      activeDeployment: null,
      predefinedTemplates: [],
      selectedGithubUrl: ''
    };
  },
  computed: {
    ...mapStores(useAuthStore),
    isDeployBtnDisabled() {
      if (this.selectedTemplateId === 'custom-git') {
        return !this.customGithubUrl.trim().startsWith('http');
      }
      return false;
    }
  },
  methods: {
    selectTemplate(temp) {
      this.selectedTemplateId = temp.id;
      this.selectedGithubUrl = temp.githubUrl;
    },
    selectCustomGit() {
      this.selectedTemplateId = 'custom-git';
      this.selectedGithubUrl = '';
    },
    async startDeployment() {
      if (this.isLoading) return;
      this.isLoading = true;
      this.authStore.setDeploying(true);
      this.error = '';
      let repoUrl = '';

      if (this.selectedTemplateId === 'custom-git') {
        repoUrl = this.customGithubUrl.trim();
      } else {
        repoUrl = this.selectedGithubUrl;
      }

      try {
        const response = await axios.post('/api/deployments', {
          userId: this.authStore.userId,
          repoUrl: repoUrl,
          deployType: this.deployType
        });

        this.activeDeployment = response.data;
        this.currentStep = 'DEPLOYING';
      } catch (err) {
        this.error = err.response?.data || 'No se pudo iniciar el despliegue. Inténtalo de nuevo.';
      } finally {
        this.isLoading = false;
      }
    },
    handleDeploySuccess(finalDeployment) {
      this.activeDeployment = finalDeployment;
      this.currentStep = 'SUCCESS';
    },
    handleDeployFailed(errMessage) {
      this.error = errMessage;
      this.currentStep = 'SELECTING';
      this.authStore.setDeploying(false);
    },
    resetSelection() {
      this.currentStep = 'SELECTING';
      this.customGithubUrl = '';
      this.activeDeployment = null;
      this.authStore.setDeploying(false);
    }
  },
  async mounted() {
    try {
      const response = await axios.get('/templates.json');
      this.predefinedTemplates = response.data;
      if (this.predefinedTemplates.length > 0) {
        this.selectedTemplateId = this.predefinedTemplates[0].id;
        this.selectedGithubUrl = this.predefinedTemplates[0].githubUrl;
      }
    } catch (err) {
      this.error = 'No se pudieron cargar las plantillas de demostración.';
      console.error('Error cargando templates.json:', err);
    }
  }
}
</script>

<style scoped>
.workspace-wrapper {
  width: 100%;
  max-width: 1100px;
  margin: 0 auto;
}

.selection-container {
  display: flex;
  flex-direction: column;
  gap: 30px;
}

.header-desc {
  text-align: center;
}

.header-desc h2 {
  font-size: 2.2rem;
  font-weight: 800;
  margin-bottom: 8px;
}

.header-desc p {
  color: var(--text-secondary);
}

.config-sections {
  display: flex;
  flex-direction: column;
  gap: 30px;
}

.section-card {
  padding: 30px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-title {
  font-size: 1.35rem;
  font-weight: 700;
  border-left: 4px solid var(--primary);
  padding-left: 12px;
}

/* INFRASTRUCTURE OPTIONS STYLE */
.infra-options {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

@media (max-width: 768px) {
  .infra-options {
    grid-template-columns: 1fr;
  }
}

.infra-card {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 22px;
  border-radius: 14px;
  border: 1px solid var(--border-glass);
  background: rgba(15, 23, 42, 0.4);
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.infra-card:hover {
  transform: translateY(-2px);
  border-color: rgba(255, 255, 255, 0.15);
}

.infra-card.active {
  border-color: var(--secondary);
  background: rgba(6, 182, 212, 0.08);
  box-shadow: 0 0 20px rgba(6, 182, 212, 0.15);
}

.infra-icon {
  font-size: 2.4rem;
}

.infra-details {
  display: flex;
  flex-direction: column;
  gap: 6px;
  position: relative;
  width: 100%;
}

.infra-name {
  font-size: 1.1rem;
  font-weight: 700;
  color: var(--text-primary);
}

.infra-desc {
  font-size: 0.85rem;
  color: var(--text-secondary);
  line-height: 1.4;
}

.speed-badge {
  align-self: flex-start;
  font-size: 0.7rem;
  font-weight: 700;
  padding: 3px 8px;
  border-radius: 6px;
  margin-top: 4px;
}

.speed-badge.s3 {
  background: rgba(16, 185, 129, 0.15);
  color: var(--success);
  border: 1px solid var(--success);
}

.speed-badge.ec2 {
  background: rgba(99, 102, 241, 0.15);
  color: var(--primary);
  border: 1px solid var(--primary);
}

/* TEMPLATES GRID STYLE */
.templates-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 20px;
}

.template-preview-card {
  border-radius: 14px;
  border: 1px solid var(--border-glass);
  background: rgba(15, 23, 42, 0.4);
  overflow: hidden;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.template-preview-card:hover {
  transform: translateY(-4px);
  border-color: rgba(255, 255, 255, 0.15);
}

.template-preview-card.active {
  border-color: var(--primary);
  box-shadow: 0 0 20px rgba(99, 102, 241, 0.2);
  background: rgba(99, 102, 241, 0.04);
}

.preview-img-wrapper {
  position: relative;
  width: 100%;
  height: 140px;
  overflow: hidden;
}

.preview-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.template-preview-card:hover .preview-img {
  transform: scale(1.05);
}

.preview-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(11, 15, 25, 0.5);
  backdrop-filter: blur(2px);
  display: flex;
  justify-content: center;
  align-items: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.template-preview-card:hover .preview-overlay {
  opacity: 1;
}

.view-btn {
  background: var(--primary);
  color: white;
  padding: 6px 16px;
  border-radius: 8px;
  font-size: 0.85rem;
  font-weight: 600;
  box-shadow: 0 4px 10px var(--primary-glow);
}

.template-info {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}

.title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.template-name {
  font-weight: 700;
  font-size: 1rem;
  color: var(--text-primary);
}

.tag-badge {
  font-size: 0.65rem;
  background: rgba(255, 255, 255, 0.08);
  padding: 2px 6px;
  border-radius: 4px;
  color: var(--text-secondary);
}

.template-desc {
  font-size: 0.8rem;
  color: var(--text-secondary);
  line-height: 1.4;
}

/* CUSTOM GIT CARD STYLE */
.custom-git-card {
  justify-content: center;
  align-items: center;
  text-align: center;
  padding: 30px 20px;
}

.git-icon-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.git-icon {
  font-size: 3rem;
}

.git-title {
  font-weight: 700;
  font-size: 1.05rem;
  color: var(--text-primary);
}

.git-desc {
  font-size: 0.8rem;
  color: var(--text-secondary);
  line-height: 1.4;
}

/* FORM STYLES */
.custom-url-form {
  margin-top: 15px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  animation: fadeIn 0.3s ease-out;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(5px); }
  to { opacity: 1; transform: translateY(0); }
}

.custom-url-form label {
  font-size: 0.9rem;
  color: var(--text-secondary);
  font-weight: 500;
}

.custom-url-form input {
  width: 100%;
}

.form-hint {
  font-size: 0.75rem;
  color: var(--text-muted);
}

/* ACTION BAR */
.actions-bar {
  display: flex;
  justify-content: center;
  margin-top: 10px;
}

.btn-large {
  padding: 16px 40px;
  font-size: 1.15rem;
}

.error-banner {
  color: #fca5a5;
  background: rgba(239, 110, 110, 0.15);
  padding: 15px;
  border-radius: 12px;
  font-size: 0.95rem;
  border: 1px solid rgba(239, 68, 68, 0.3);
  text-align: center;
}
</style>
