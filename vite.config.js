import {defineConfig} from 'vite'
import importSideEffectPlugin from '@raquo/vite-plugin-import-side-effect'
import scalaJSPlugin from '@scala-js/vite-plugin-scalajs'

export default defineConfig({
  root: 'web/src/glue',
  publicDir: '../../assets',
  build: {
    outDir: '../../../target/dist'
  },
  server: {
    proxy: {
      '/api': 'http://localhost:8083'
    }
  },
  plugins: [
    importSideEffectPlugin({
      // See https://github.com/raquo/vite-plugin-import-side-effect
      defNames: ['importStyle'],
      rewriteModuleIds: ['**/*.less', '**/*.css']
    }),
    scalaJSPlugin()
  ]
})
