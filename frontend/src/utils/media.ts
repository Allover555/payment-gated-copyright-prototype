const DEFAULT_IPFS_GATEWAY = 'http://127.0.0.1:9080/ipfs/'

type MediaLike = {
  id?: number | string | null
  ipfsCid?: string | null
  fileUrl?: string | null
}

function normalizeGateway(gateway: string) {
  const trimmed = gateway.trim()
  if (!trimmed) return DEFAULT_IPFS_GATEWAY
  return trimmed.endsWith('/') ? trimmed : `${trimmed}/`
}

const gatewayUrl = normalizeGateway(import.meta.env.VITE_IPFS_GATEWAY || DEFAULT_IPFS_GATEWAY)

export function ipfsUrl(cid?: string | null) {
  const value = String(cid || '').trim()
  if (!value) return ''
  if (/^https?:\/\//i.test(value)) return value
  const normalizedCid = value.replace(/^ipfs:\/\//i, '').replace(/^\/?ipfs\//i, '')
  return `${gatewayUrl}${encodeURIComponent(normalizedCid)}`
}

function directFileUrl(fileUrl?: string | null) {
  const value = String(fileUrl || '').trim()
  if (!value) return ''
  if (/^(https?:|blob:|data:)/i.test(value)) return value
  if (value.startsWith('/')) return value
  return `/${value.replace(/^\/+/, '')}`
}

export function mediaUrl(item: MediaLike) {
  return ipfsUrl(item.ipfsCid) || directFileUrl(item.fileUrl)
}

export function mediaKey(item: MediaLike) {
  return String(item.id ?? item.ipfsCid ?? item.fileUrl ?? '')
}
