import { memo } from 'react'
import styles from './KPICard.module.css'

const KPICard = memo(function KPICard({ label, value, variant = 'default' }) {
  return (
    <article className={`${styles.card} ${variant === 'positive' ? styles.positive : ''}`}>
      <p className={styles.label}>{label}</p>
      <p className={styles.value}>{value}</p>
    </article>
  )
})

export default KPICard
