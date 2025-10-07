<template>
  <div class="oauth-callback-container">
    <el-card class="callback-card">
      <div class="callback-content">
        <div v-if="loading" class="loading-section">
          <i class="el-icon-loading loading-icon"></i>
          <h2>正在处理登录...</h2>
          <p>请稍候，正在验证您的身份信息</p>
        </div>
        
        <div v-else-if="error" class="error-section">
          <i class="el-icon-warning-outline error-icon"></i>
          <h2>登录失败</h2>
          <p class="error-message">{{ errorMessage }}</p>
          <div class="action-buttons">
            <el-button type="primary" @click="goToHome">返回首页</el-button>
            <el-button @click="retryLogin">重新登录</el-button>
          </div>
        </div>
        
        <div v-else class="success-section">
          <i class="el-icon-success success-icon"></i>
          <h2>登录成功</h2>
          <p>欢迎回来，{{ userInfo.nickname || userInfo.username }}</p>
          <p class="redirect-message">正在跳转...</p>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script>
import api from '@/common/api';
import mMessage from '@/common/message';
import { mapActions } from 'vuex';

export default {
  name: 'OAuth2Callback',
  data() {
    return {
      loading: true,
      error: false,
      errorMessage: '',
      userInfo: {},
      provider: '',
    };
  },
  mounted() {
    this.handleCallback();
  },
  methods: {
    ...mapActions(['changeModalStatus']),
    
    async handleCallback() {
      // 获取URL参数
      const urlParams = new URLSearchParams(window.location.search);
      const code = urlParams.get('code');
      const state = urlParams.get('state');
      const error = urlParams.get('error');
      const errorDescription = urlParams.get('error_description');
      
      // 从路由获取provider
      this.provider = this.$route.params.provider;
      
      if (error) {
        this.showError(errorDescription || '授权失败: ' + error);
        return;
      }
      
      if (!code) {
        this.showError('授权码缺失');
        return;
      }
      
      try {
        // 调用后端回调接口
        const response = await api.oauthCallback(this.provider, code, state);
        
        if (response.data.status === 0) {
          // 登录成功
          const jwt = response.headers['authorization'];
          const userInfo = response.data.data;
          
          // 保存token和用户信息
          this.$store.commit('changeUserToken', jwt);
          this.$store.dispatch('setUserInfo', userInfo);
          
          this.userInfo = userInfo;
          this.loading = false;
          
          mMessage.success('登录成功！');
          
          // 延迟跳转
          setTimeout(() => {
            this.redirectAfterLogin();
          }, 1500);
        } else {
          this.showError(response.data.msg || '登录失败');
        }
      } catch (err) {
        console.error('OAuth2回调处理失败:', err);
        this.showError(err.response?.data?.msg || '登录处理失败，请重试');
      }
    },
    
    showError(message) {
      this.loading = false;
      this.error = true;
      this.errorMessage = message;
    },
    
    redirectAfterLogin() {
      // 获取之前保存的重定向URL
      const redirectUrl = localStorage.getItem('redirect_url');
      localStorage.removeItem('redirect_url');
      
      if (redirectUrl && !redirectUrl.includes('/oauth2/callback')) {
        // 跳转到之前的页面
        window.location.href = redirectUrl;
      } else {
        // 默认跳转到首页
        this.$router.push('/');
      }
    },
    
    goToHome() {
      this.$router.push('/');
    },
    
    retryLogin() {
      // 打开登录弹窗
      this.changeModalStatus({ mode: 'Login', visible: true });
      this.$router.push('/');
    },
  },
};
</script>

<style scoped>
.oauth-callback-container {
  min-height: calc(100vh - 200px);
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.callback-card {
  max-width: 500px;
  width: 100%;
  border-radius: 10px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.1);
}

.callback-content {
  padding: 40px;
  text-align: center;
}

.loading-section,
.error-section,
.success-section {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.loading-icon {
  font-size: 48px;
  color: #409EFF;
  animation: spin 2s linear infinite;
}

.error-icon {
  font-size: 48px;
  color: #F56C6C;
  margin-bottom: 20px;
}

.success-icon {
  font-size: 48px;
  color: #67C23A;
  margin-bottom: 20px;
}

h2 {
  margin: 20px 0 10px;
  color: #303133;
  font-size: 24px;
}

p {
  color: #606266;
  font-size: 14px;
  margin: 10px 0;
}

.error-message {
  color: #F56C6C;
  margin: 20px 0;
  font-size: 14px;
}

.action-buttons {
  margin-top: 30px;
  display: flex;
  gap: 15px;
  justify-content: center;
}

.redirect-message {
  color: #909399;
  font-size: 12px;
  margin-top: 20px;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

/* 响应式设计 */
@media (max-width: 768px) {
  .callback-content {
    padding: 30px 20px;
  }
  
  h2 {
    font-size: 20px;
  }
}
</style>