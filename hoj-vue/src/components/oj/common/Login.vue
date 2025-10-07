<template>
  <div>
    <el-form
      :model="formLogin"
      :rules="rules"
      ref="formLogin"
      label-width="100px"
    >
      <el-form-item prop="username">
        <el-input
          v-model="formLogin.username"
          prefix-icon="el-icon-user-solid"
          :placeholder="$t('m.Login_Username')"
          width="100%"
          @keyup.enter.native="enterHandleLogin"
        ></el-input>
      </el-form-item>
      <el-form-item prop="password">
        <el-input
          v-model="formLogin.password"
          prefix-icon="el-icon-lock"
          :placeholder="$t('m.Login_Password')"
          type="password"
          @keyup.enter.native="enterHandleLogin"
        ></el-input>
      </el-form-item>
    </el-form>
    <div class="footer">
      <el-button
        type="primary"
        v-if="!needVerify"
        @click="handleLogin"
        :loading="btnLoginLoading"
        >{{ $t('m.Login_Btn') }}</el-button
      >
      <el-popover
        placement="bottom"
        width="350"
        v-model="loginSlideBlockVisible"
        trigger="click"
        v-else
      >
        <el-button type="primary" :loading="btnLoginLoading" slot="reference">{{
          $t('m.Login_Btn')
        }}</el-button>
        <slide-verify
          :l="42"
          :r="10"
          :w="325"
          :h="100"
          :accuracy="3"
          :imgs="imgs"
          @success="handleLogin"
          :slider-text="$t('m.Slide_Verify')"
          ref="slideBlock"
          v-if="!verify.loginSuccess"
        >
        </slide-verify>
        <el-alert
          :title="$t('m.Slide_Verify_Success')"
          type="success"
          :description="verify.loginMsg"
          v-show="verify.loginSuccess"
          :center="true"
          :closable="false"
          show-icon
        >
        </el-alert>
      </el-popover>
      
      <!-- OAuth2 登录按钮 -->
      <div class="oauth-login-section" v-if="oauthProviders.length > 0">
        <el-divider>{{ $t('m.Or_Login_With') || '或使用以下方式登录' }}</el-divider>
        <div class="oauth-buttons">
          <el-button
            v-for="provider in oauthProviders"
            :key="provider.provider"
            class="oauth-btn"
            :style="{ backgroundColor: provider.buttonColor || '#409EFF', color: '#fff' }"
            @click="handleOAuth(provider.provider)"
            :loading="oauthLoading[provider.provider]"
            size="small"
          >
            <i :class="provider.iconClass || 'el-icon-user'"></i>
            {{ provider.providerName }}
          </el-button>
        </div>
      </div>
      
      <el-link
        v-if="websiteConfig.register"
        type="primary"
        @click="switchMode('Register')"
        >{{ $t('m.Login_No_Account') }}</el-link
      >
      <el-link
        type="primary"
        @click="switchMode('ResetPwd')"
        style="float: right"
        >{{ $t('m.Login_Forget_Password') }}</el-link
      >
    </div>
  </div>
</template>
<script>
import { mapGetters, mapActions } from 'vuex';
import api from '@/common/api';
import mMessage from '@/common/message';
export default {
  data() {
    return {
      btnLoginLoading: false,
      verify: {
        loginSuccess: false,
        loginMsg: '',
      },
      needVerify: false,
      formLogin: {
        username: '',
        password: '',
      },
      imgs:[
        "https://picsum.photos/325/100?random=1",
        "https://picsum.photos/325/100?random=2",
        "https://picsum.photos/325/100?random=3",
        "https://picsum.photos/325/100?random=4",
        "https://picsum.photos/325/100?random=5",
        "https://picsum.photos/325/100?random=6",
        "https://picsum.photos/325/100?random=7",
        "https://picsum.photos/325/100?random=8",
        "https://picsum.photos/325/100?random=9",
        "https://picsum.photos/325/100?random=10"
      ],
      loginSlideBlockVisible: false,
      oauthProviders: [], // OAuth2提供商列表
      oauthLoading: {}, // OAuth2加载状态
      rules: {
        username: [
          {
            required: true,
            message: this.$i18n.t('m.Username_Check_Required'),
            trigger: 'blur',
          },
          {
            max: 20,
            message: this.$i18n.t('m.Username_Check_Max'),
            trigger: 'blur',
          },
        ],
        password: [
          {
            required: true,
            message: this.$i18n.t('m.Password_Check_Required'),
            trigger: 'blur',
          },
          {
            min: 6,
            max: 20,
            message: this.$i18n.t('m.Password_Check_Between'),
            trigger: 'blur',
          },
        ],
      },
    };
  },
  mounted() {
    // 获取可用的OAuth2提供商
    this.getOAuthProviders();
  },
  methods: {
    ...mapActions(['changeModalStatus']),
    
    // 获取OAuth2提供商列表
    getOAuthProviders() {
      api.getOAuthProviders().then(res => {
        if (res.data.data) {
          this.oauthProviders = res.data.data.filter(p => p.provider !== 'telegram'); // Telegram需要特殊处理
          // 初始化加载状态
          this.oauthProviders.forEach(provider => {
            this.$set(this.oauthLoading, provider.provider, false);
          });
        }
      }).catch(() => {
        // 获取失败也不影响正常登录
      });
    },
    
    // 处理OAuth2登录
    async handleOAuth(provider) {
      this.$set(this.oauthLoading, provider, true);
      try {
        const res = await api.getOAuthAuthorizeUrl(provider);
        if (res.data.data && res.data.data.authUrl) {
          // 保存当前页面URL，登录后返回
          localStorage.setItem('redirect_url', window.location.href);
          // 跳转到OAuth2授权页面
          window.location.href = res.data.data.authUrl;
        } else {
          this.$message.error('获取授权链接失败');
        }
      } catch (error) {
        this.$message.error('OAuth2登录失败');
      } finally {
        this.$set(this.oauthLoading, provider, false);
      }
    },
    
    switchMode(mode) {
      this.changeModalStatus({
        mode,
        visible: true,
      });
    },
    enterHandleLogin() {
      if (this.needVerify) {
        this.visible.loginSlideBlock = true;
      } else {
        this.handleLogin();
      }
    },
    handleLogin(times) {
      if (this.needVerify) {
        this.verify.loginSuccess = true;
        let time = (times / 1000).toFixed(1);
        this.verify.loginMsg = 'Total time ' + time + 's';
        setTimeout(() => {
          this.loginSlideBlockVisible = false;
          this.verify.loginSuccess = false;
        }, 1000);
      }
      this.$refs['formLogin'].validate((valid) => {
        if (valid) {
          this.btnLoginLoading = true;
          let formData = Object.assign({}, this.formLogin);
          api.login(formData).then(
            (res) => {
              this.btnLoginLoading = false;
              this.changeModalStatus({ visible: false });
              const jwt = res.headers['authorization'];
              this.$store.commit('changeUserToken', jwt);
              this.$store.dispatch('setUserInfo', res.data.data);
              this.$store.dispatch('incrLoginFailNum', true);
              mMessage.success(this.$i18n.t('m.Welcome_Back'));
            },
            (_) => {
              this.$store.dispatch('incrLoginFailNum', false);
              this.btnLoginLoading = false;
            }
          );
        }
      });
    },
  },
  computed: {
    ...mapGetters(['modalStatus', 'loginFailNum','websiteConfig']),
    visible: {
      get() {
        return this.modalStatus.visible;
      },
      set(value) {
        this.changeModalStatus({ visible: value });
      },
    },
  },
  watch: {
    loginFailNum(newVal, oldVal) {
      if (newVal >= 5) {
        this.needVerify = true;
      } else {
        this.needVerify = false;
      }
    },
  },
};
</script>
<style scoped>
.footer {
  overflow: auto;
  margin-top: 20px;
  margin-bottom: -15px;
  text-align: left;
}
/deep/.el-button {
  margin: 0 0 15px 0;
  width: 100%;
}

/deep/ .el-form-item__content {
  margin-left: 0px !important;
}

/* OAuth2登录样式 */
.oauth-login-section {
  margin-top: 20px;
}

.oauth-buttons {
  display: flex;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
}

.oauth-buttons .oauth-btn {
  flex: 1;
  min-width: 30%;
  margin: 0 0 10px 0;
}

.oauth-buttons .oauth-btn i {
  margin-right: 5px;
}

/deep/ .el-divider--horizontal {
  margin: 15px 0;
}

/deep/ .el-divider__text {
  background: #fff;
  padding: 0 10px;
  font-size: 14px;
  color: #909399;
}
</style>
