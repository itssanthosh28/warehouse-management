const ensureArray = (value) => (Array.isArray(value) ? value : [])

const normalizeMove = (move = {}) => ({
  sku: move.sku || '',
  fromZone: move.fromZone || '',
  toZone: move.toZone || '',
  distanceSaved: Number(move.distanceSaved) || 0,
  priorityScore: Number(move.priorityScore) || 0,
})

const normalizeResponse = (payload = {}) => ({
  baselineDistance: Number(payload.baselineDistance) || 0,
  optimizedDistance: Number(payload.optimizedDistance) || 0,
  improvementPercent: Number(payload.improvementPercent) || 0,
  daysRequired: Number(payload.daysRequired) || 0,
  reallocationPlan: ensureArray(payload.reallocationPlan).map(normalizeMove),
  dailyBatches: ensureArray(payload.dailyBatches).map((batch) =>
    ensureArray(batch).slice(0, 200).map(normalizeMove),
  ),
})

export async function fetchOptimizationData({ signal } = {}) {
  const response = await fetch('/api/optimize', { signal })

  if (!response.ok) {
    throw new Error(`API request failed (${response.status})`)
  }

  const payload = await response.json()
  return normalizeResponse(payload)
}
