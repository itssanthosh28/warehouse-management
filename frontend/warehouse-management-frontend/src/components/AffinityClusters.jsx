import { memo, useMemo } from 'react'
import styles from './AffinityClusters.module.css'

const ZONE_COLORS = [
  'var(--zone-1)',
  'var(--zone-2)',
  'var(--zone-3)',
  'var(--zone-4)',
  'var(--zone-5)',
  'var(--zone-6)',
]

const formatNumber = (value) =>
  new Intl.NumberFormat('en-US', {
    maximumFractionDigits: 2,
  }).format(value)

const AffinityClusters = memo(function AffinityClusters({ reallocationPlan }) {
  const clusters = useMemo(() => {
    const grouped = reallocationPlan.reduce((accumulator, move) => {
      if (move.toZone === 'A01') {
        return accumulator
      }

      if (!accumulator[move.toZone]) {
        accumulator[move.toZone] = []
      }

      accumulator[move.toZone].push(move)
      return accumulator
    }, {})

    return Object.entries(grouped)
      .map(([zone, moves]) => {
        const topSkus = [...moves]
          .sort((left, right) => right.priorityScore - left.priorityScore)
          .slice(0, 3)

        const totalDistanceSaved = moves.reduce((sum, move) => sum + move.distanceSaved, 0)

        return {
          zone,
          moves,
          totalDistanceSaved,
          topSkus,
        }
      })
      .sort((left, right) => right.moves.length - left.moves.length)
  }, [reallocationPlan])

  if (!clusters.length) {
    return <p className={styles.empty}>No destination storage zones found.</p>
  }

  return (
    <div className={styles.grid}>
      {clusters.map((cluster, index) => (
        <article
          key={cluster.zone}
          className={styles.card}
          style={{
            '--zone-color': ZONE_COLORS[index % ZONE_COLORS.length],
          }}
        >
          <header className={styles.header}>
            <p className={styles.zoneLabel}>Zone</p>
            <h3>{cluster.zone}</h3>
          </header>

          <p className={styles.metric}>{cluster.moves.length} inbound products</p>
          <p className={styles.metricSub}>{formatNumber(cluster.totalDistanceSaved)} total distance saved</p>

          <div>
            <p className={styles.subheading}>Top SKUs by priority</p>
            <ul className={styles.skuList}>
              {cluster.topSkus.map((move) => (
                <li key={`${cluster.zone}-${move.sku}`}>
                  <span>{move.sku}</span>
                  <span>{formatNumber(move.priorityScore)}</span>
                </li>
              ))}
            </ul>
          </div>
        </article>
      ))}
    </div>
  )
})

export default AffinityClusters
