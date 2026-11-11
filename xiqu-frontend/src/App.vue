<template>
  <div id="app">
    <Navigation v-if="showNav" />
    <router-view />
  </div>
</template>

<script>
import Navigation from '@/components/Navigation.vue'

export default {
  name: 'App',
  components: { Navigation },
  computed: {
    // 登录/注册/兴趣选择页不显示全局导航
    showNav() {
      return !['/login', '/register', '/interests'].includes(this.$route.path)
    }
  }
}
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  background: #f5f5f5;
}
</style>