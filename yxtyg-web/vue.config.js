const { defineConfig } = require('@vue/cli-service')

const apiProxyTarget = process.env.API_PROXY_TARGET || 'http://localhost:10010'

module.exports = defineConfig({
  transpileDependencies: true,
  lintOnSave: false,
  devServer: {
    port: 10011,
    proxy: {
      '/api': {
        target: apiProxyTarget,
        changeOrigin: true
      }
    }
  }
})
