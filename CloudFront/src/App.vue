<template>
  <div class="app-container">
    <!-- Header principal de navegación -->
    <header v-if="authStore.isAuthenticated" class="main-header glass-panel">
      <div class="logo-section">
        <div class="pulse-dot"></div>
        <h1 class="logo-text text-neon-cyan">CloudLauncher</h1>
        <span class="badge">CUPA '26</span>
      </div>
      
      <nav class="nav-section">
        <span class="user-greeting">
          Hola, <strong class="text-neon-purple">{{ authStore.user.displayName }}</strong>
        </span>
        <router-link v-if="authStore.isAdmin" to="/admin" class="nav-link btn-cyber-outline admin-btn">
          🔧 Admin Panel
        </router-link>
        <router-link v-if="authStore.isAuthenticated && $route.path === '/admin'" to="/" class="nav-link btn-cyber-outline">
          🚀 Volver
        </router-link>
        <button v-if="!authStore.isDeploying" @click="handleLogout" class="btn-logout">
          Salir
        </button>
      </nav>
    </header>

    <!-- Contenido principal -->
    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<script>
import { mapStores } from 'pinia';
import { useAuthStore } from './stores/auth';

export default {
  computed: {
    ...mapStores(useAuthStore)
  },
  methods: {
    handleLogout() {
      this.authStore.logout();
      this.$router.push('/login');
    }
  }
}
</script>

<style scoped>
.app-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.main-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 20px;
  padding: 15px 30px;
  border-radius: 12px;
}

.logo-section {
  display: flex;
  align-items: center;
  gap: 12px;
}

.pulse-dot {
  width: 10px;
  height: 10px;
  background-color: var(--secondary);
  border-radius: 50%;
  box-shadow: 0 0 10px var(--secondary-glow);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(6, 182, 212, 0.7); }
  70% { transform: scale(1); box-shadow: 0 0 0 8px rgba(6, 182, 212, 0); }
  100% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(6, 182, 212, 0); }
}

.logo-text {
  font-size: 1.5rem;
  font-weight: 800;
  letter-spacing: -0.5px;
}

.badge {
  background: rgba(99, 102, 241, 0.2);
  border: 1px solid var(--primary);
  color: var(--text-primary);
  font-size: 0.75rem;
  padding: 2px 8px;
  border-radius: 20px;
  font-weight: 500;
}

.nav-section {
  display: flex;
  align-items: center;
  gap: 20px;
}

.user-greeting {
  font-size: 0.95rem;
}

.nav-link {
  text-decoration: none;
  font-size: 0.9rem;
}

.admin-btn {
  border-color: var(--warning);
  color: var(--warning);
}
.admin-btn:hover {
  background: rgba(245, 158, 11, 0.1);
  box-shadow: 0 0 15px rgba(245, 158, 11, 0.3);
}

.btn-logout {
  background: transparent;
  color: var(--text-muted);
  border: none;
  cursor: pointer;
  font-size: 0.9rem;
  transition: color 0.3s;
}

.btn-logout:hover {
  color: var(--danger);
}

.main-content {
  flex: 1;
  padding: 10px 20px 40px 20px;
  display: flex;
  justify-content: center;
  align-items: center;
}

@media (max-width: 768px) {
  .main-header {
    flex-direction: column;
    gap: 15px;
    padding: 15px;
  }
  .nav-section {
    flex-direction: column;
    gap: 10px;
    align-items: center;
  }
  .user-greeting {
    text-align: center;
  }
}
</style>
