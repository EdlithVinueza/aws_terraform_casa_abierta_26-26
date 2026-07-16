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

<script setup>
import { ref, computed, onMounted } from 'vue';
import { useAuthStore } from '../stores/auth';
import axios from 'axios';
import DeployConsole from './DeployConsole.vue';
import DeploySuccess from './DeploySuccess.vue';

const authStore = useAuthStore();

const currentStep = ref('SELECTING'); // SELECTING, DEPLOYING, SUCCESS
const deployType = ref('s3'); // s3, ec2
const isLoading = ref(false);
const selectedTemplateId = ref(''); // portfolio, landing, agency, custom-git
const customGithubUrl = ref('');
const error = ref('');
const activeDeployment = ref(null);

const predefinedTemplates = ref([]);
const selectedGithubUrl = ref('');

onMounted(async () => {
  try {
    const response = await axios.get('/templates.json');
    predefinedTemplates.value = response.data;
    if (predefinedTemplates.value.length > 0) {
      selectedTemplateId.value = predefinedTemplates.value[0].id;
      selectedGithubUrl.value = predefinedTemplates.value[0].githubUrl;
    }
  } catch (err) {
    error.value = 'No se pudieron cargar las plantillas de demostración.';
    console.error('Error cargando templates.json:', err);
  }
});

const selectTemplate = (temp) => {
  selectedTemplateId.value = temp.id;
  selectedGithubUrl.value = temp.githubUrl;
};

const selectCustomGit = () => {
  selectedTemplateId.value = 'custom-git';
  selectedGithubUrl.value = '';
};

const isDeployBtnDisabled = computed(() => {
  if (selectedTemplateId.value === 'custom-git') {
    return !customGithubUrl.value.trim().startsWith('http');
  }
  return false;
});

const startDeployment = async () => {
  if (isLoading.value) return;
  isLoading.value = true;
  authStore.setDeploying(true);
  error.value = '';
  let repoUrl = '';

  if (selectedTemplateId.value === 'custom-git') {
    repoUrl = customGithubUrl.value.trim();
  } else {
    // Si es EC2, pasamos el repositorio real para que Nginx lo clone.
    // Si es S3, pasamos "template:<nombre>" por si el backend quiere usar la copia local optimizada en resources,
    // o el repoUrl real directamente si la PC tiene internet. 
    // Para asegurar robustez y local-offline en S3 si falla la red, mantenemos "template:<id>" en el backend.
    if (deployType.value === 's3') {
      repoUrl = `template:${selectedTemplateId.value}`;
    } else {
      repoUrl = selectedGithubUrl.value;
    }
  }

  try {
    const response = await axios.post('/api/deployments', {
      userId: authStore.userId,
      repoUrl: repoUrl,
      deployType: deployType.value
    });

    activeDeployment.value = response.data;
    currentStep.value = 'DEPLOYING';
  } catch (err) {
    error.value = err.response?.data || 'No se pudo iniciar el despliegue. Inténtalo de nuevo.';
  } finally {
    isLoading.value = false;
  }
};

const handleDeploySuccess = (finalDeployment) => {
  activeDeployment.value = finalDeployment;
  currentStep.value = 'SUCCESS';
};

const handleDeployFailed = (errMessage) => {
  error.value = errMessage;
  currentStep.value = 'SELECTING';
  authStore.setDeploying(false);
};

const resetSelection = () => {
  currentStep.value = 'SELECTING';
  customGithubUrl.value = '';
  activeDeployment.value = null;
  authStore.setDeploying(false);
};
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
