export interface ImageCompressOptions {
  enabled: boolean
  quality: number
  maxWidth: number
}

const DEFAULT_OPTIONS: ImageCompressOptions = {
  enabled: true,
  quality: 82,
  maxWidth: 1920,
}

function optionsFromConfig(config?: Record<string, string>): ImageCompressOptions {
  if (!config) return DEFAULT_OPTIONS
  const quality = Number(config.image_webp_quality)
  const maxWidth = Number(config.image_webp_max_width)
  return {
    enabled: config.image_webp_enabled !== 'false',
    quality: Number.isFinite(quality) && quality >= 1 && quality <= 100 ? quality : 82,
    maxWidth: Number.isFinite(maxWidth) && maxWidth >= 0 ? maxWidth : 1920,
  }
}

function loadImage(file: File): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file)
    const image = new Image()
    image.onload = () => {
      URL.revokeObjectURL(url)
      resolve(image)
    }
    image.onerror = () => {
      URL.revokeObjectURL(url)
      reject(new Error('图片解码失败'))
    }
    image.src = url
  })
}

function webpName(fileName: string): string {
  const dot = fileName.lastIndexOf('.')
  const base = dot > 0 ? fileName.slice(0, dot) : fileName
  return `${base}.webp`
}

/**
 * 上传前将图片压缩并转为 WebP；GIF / SVG 等类型保持原样。
 */
export async function compressImageToWebp(
  file: File,
  options: Partial<ImageCompressOptions> = {},
): Promise<File> {
  const opts = { ...DEFAULT_OPTIONS, ...options }
  if (!opts.enabled || !file.type.startsWith('image/')) return file
  if (file.type === 'image/gif' || file.type === 'image/svg+xml' || file.type === 'image/x-icon') {
    return file
  }
  try {
    const image = await loadImage(file)
    const naturalWidth = image.naturalWidth || image.width
    const naturalHeight = image.naturalHeight || image.height
    if (!naturalWidth || !naturalHeight) return file
    const scale = opts.maxWidth > 0 && naturalWidth > opts.maxWidth ? opts.maxWidth / naturalWidth : 1
    const width = Math.max(1, Math.round(naturalWidth * scale))
    const height = Math.max(1, Math.round(naturalHeight * scale))
    const canvas = document.createElement('canvas')
    canvas.width = width
    canvas.height = height
    const ctx = canvas.getContext('2d')
    if (!ctx) return file
    ctx.drawImage(image, 0, 0, width, height)
    const blob = await new Promise<Blob | null>((resolve) => {
      canvas.toBlob(resolve, 'image/webp', opts.quality / 100)
    })
    if (!blob) return file
    if (file.type === 'image/webp' && blob.size >= file.size) {
      return file
    }
    return new File([blob], webpName(file.name), {
      type: 'image/webp',
      lastModified: Date.now(),
    })
  } catch {
    return file
  }
}

export { optionsFromConfig }
