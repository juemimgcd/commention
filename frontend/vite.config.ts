import { defineConfig, type PreviewServer, type ViteDevServer } from 'vite'
import vue from '@vitejs/plugin-vue'
import { readFile, realpath } from 'node:fs/promises'
import { resolve } from 'node:path'

const proxy = {
  '/api/': {
    target: process.env.API_TARGET || 'http://127.0.0.1:18081',
    rewrite: (path: string) => path.slice(4),
  },
}

// The lab writes photos to disk but has no HTTP endpoint to read them.
function mountPhotos(server: ViteDevServer | PreviewServer) {
  const root = resolve('..', process.env.HMDP_UPLOAD_DIR || 'uploads')
  server.middlewares.use('/blogs', async (req, res, next) => {
    const path = req.url?.split('?')[0]
    if (req.method !== 'GET' || !path || !/^\/[1-9]\d*\/[a-f0-9-]{36}\.(jpg|png)$/.test(path)) {
      res.writeHead(404).end()
      return
    }
    const file = root + '/blogs' + path
    try {
      if (await realpath(file) !== file) {
        res.writeHead(404).end()
        return
      }
      const bytes = await readFile(file)
      res.setHeader('Content-Type', path.endsWith('.jpg') ? 'image/jpeg' : 'image/png')
      res.end(bytes)
    } catch (error) {
      if ((error as NodeJS.ErrnoException).code === 'ENOENT') res.writeHead(404).end()
      else next(error)
    }
  })
}

export default defineConfig({
  plugins: [vue(), { name: 'lab-photos', configureServer: mountPhotos, configurePreviewServer: mountPhotos }],
  server: { proxy },
  preview: { proxy },
})
