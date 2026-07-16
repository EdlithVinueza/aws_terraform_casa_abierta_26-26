<template>
  <div class="login-wrapper">
    <div class="login-card glass-panel">
      <div class="card-header">
        <h2 class="text-neon-purple">Bienvenido a la Nube</h2>
        <p>Despliega tu propia web en AWS en menos de 2 minutos</p>
      </div>

      <form @submit.prevent="handleSubmit" class="login-form">
        <div class="input-group">
          <label for="email">Correo Electrónico</label>
          <input 
            type="email" 
            id="email" 
            v-model="email" 
            required 
            placeholder="tu@correo.com"
            class="input-cyber"
          />
        </div>

        <!-- Solo mostrar si NO es el correo de admin -->
        <div v-if="!isAdminEmail" class="input-group">
          <label for="name">Tu Nombre</label>
          <input 
            type="text" 
            id="name" 
            v-model="displayName" 
            :required="!isAdminEmail" 
            placeholder="Escribe tu nombre"
            class="input-cyber"
          />
        </div>

        <!-- Solo mostrar si ES el correo de admin -->
        <div v-if="isAdminEmail" class="input-group">
          <label for="password">Contraseña de Administrador</label>
          <input 
            type="password" 
            id="password" 
            v-model="password" 
            required 
            placeholder="••••••••"
            class="input-cyber"
          />
        </div>

        <div v-if="error" class="error-msg">
          ⚠️ {{ error }}
        </div>

        <button type="submit" :disabled="loading" class="btn-cyber w-full">
          <span v-if="loading">Conectando...</span>
          <span v-else>{{ isAdminEmail ? 'Entrar como Admin' : 'Comenzar Experiencia' }}</span>
        </button>
      </form>
      
      <div class="card-footer">
        <span>Casa Abierta 2026 — Plataforma Educativa</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue';
import { useAuthStore } from '../stores/auth';
import { useRouter } from 'vue-router';

const authStore = useAuthStore();
const router = useRouter();

const email = ref('');
const displayName = ref('');
const password = ref('');
const error = ref('');
const loading = ref(false);

const isAdminEmail = computed(() => {
  return email.value.trim().toLowerCase() === 'admin@casabierta.com';
});

const handleSubmit = async () => {
  error.value = '';
  loading.value = true;
  
  try {
    const success = await authStore.login(
      email.value, 
      isAdminEmail.value ? 'Admin' : displayName.value, 
      isAdminEmail.value ? password.value : null
    );
    
    if (success) {
      if (authStore.isAdmin) {
        router.push('/admin');
      } else {
        router.push('/');
      }
    }
  } catch (err) {
    error.value = err.response?.data || 'Acceso incorrecto. Verifica tus datos.';
  } finally {
    loading.value = false;
  }
};
</script>

<style scoped>
.login-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 70vh;
  width: 100%;
}

.login-card {
  width: 100%;
  max-width: 450px;
  padding: 40px;
  display: flex;
  flex-direction: column;
  gap: 30px;
}

.card-header {
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.card-header h2 {
  font-size: 2rem;
  font-weight: 800;
}

.card-header p {
  color: var(--text-secondary);
  font-size: 0.95rem;
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.input-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.input-group label {
  font-size: 0.9rem;
  font-weight: 500;
  color: var(--text-secondary);
}

.error-msg {
  color: #fca5a5;
  background: rgba(239, 110, 110, 0.15);
  padding: 10px;
  border-radius: 8px;
  font-size: 0.85rem;
  border: 1px solid rgba(239, 68, 68, 0.3);
}

.w-full {
  width: 100%;
}

.card-footer {
  text-align: center;
  font-size: 0.8rem;
  color: var(--text-muted);
  border-top: 1px solid var(--border-glass);
  padding-top: 20px;
}
</style>
