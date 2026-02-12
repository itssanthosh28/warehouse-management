import { useEffect, useMemo, useState } from 'react'
import { fetchOptimizationData } from './api'
import KPICard from './components/KPICard'
import ReallocationTable from './components/ReallocationTable'
import DailyBatchAccordion from './components/DailyBatchAccordion'
import AffinityClusters from './components/AffinityClusters'
import styles from './App.module.css'

const formatMetric = (value, suffix = '') => {
  if (typeof value !== 'number' || Number.isNaN(value)) {
    return '--'
  }

  return `${new Intl.NumberFormat('en-US', {
    maximumFractionDigits: 2,
  }).format(value)}${suffix}`
}

function App() {
  const [data, setData] = useState(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')

  const loadData = async (signal) => {
    setIsLoading(true)
    setError('')

    try {
      const response = await fetchOptimizationData({ signal })
      setData(response)
    } catch (err) {
      if (err.name !== 'AbortError') {
        setError(err.message || 'Unable to load optimization data.')
      }
    } finally {
      if (!signal.aborted) {
        setIsLoading(false)
      }
    }
  }

  useEffect(() => {
    const controller = new AbortController()
    loadData(controller.signal)
    return () => controller.abort()
  }, [])

  const kpis = useMemo(() => {
    if (!data) {
      return []
    }

    return [
      {
        id: 'baseline',
        label: 'Baseline Distance',
        value: formatMetric(data.baselineDistance),
      },
      {
        id: 'optimized',
        label: 'Optimized Distance',
        value: formatMetric(data.optimizedDistance),
      },
      {
        id: 'improvement',
        label: 'Improvement Percent',
        value: formatMetric(data.improvementPercent, '%'),
        variant: 'positive',
      },
      {
        id: 'days',
        label: 'Days Required',
        value: formatMetric(data.daysRequired),
      },
    ]
  }, [data])

  return (
    <div className={styles.appShell}>
      <div className={styles.backdrop} aria-hidden="true" />
      <main className={styles.container}>
        <header className={styles.header}>
          <p className={styles.eyebrow}>Warehouse Optimization</p>
          <h1 className={styles.title}>Product Reallocation Command Center</h1>
          <p className={styles.subtitle}>
            Optimize storage zones to reduce walking distance and improve picking efficiency.
          </p>
        </header>

        {isLoading && (
          <section className={styles.stateCard}>
            <h2>Loading optimization data</h2>
            <p>Calculating warehouse reallocation plan and daily execution batches...</p>
          </section>
        )}

        {!isLoading && error && (
          <section className={styles.stateCard}>
            <h2>Unable to load data</h2>
            <p>{error}</p>
            <button
              type="button"
              className={styles.retryButton}
              onClick={() => {
                const controller = new AbortController()
                loadData(controller.signal)
              }}
            >
              Retry
            </button>
          </section>
        )}

        {!isLoading && !error && data && (
          <>
            <section>
              <div className={styles.kpiGrid}>
                {kpis.map((item) => (
                  <KPICard
                    key={item.id}
                    label={item.label}
                    value={item.value}
                    variant={item.variant}
                  />
                ))}
              </div>
            </section>

            <section className={styles.panel}>
              <h2>Reallocation Plan</h2>
              <ReallocationTable reallocationPlan={data.reallocationPlan} />
            </section>

            <section className={styles.panel}>
              <h2>Daily Execution Batches</h2>
              <DailyBatchAccordion dailyBatches={data.dailyBatches} />
            </section>

            <section className={styles.panel}>
              <h2>Affinity Clusters</h2>
              <AffinityClusters reallocationPlan={data.reallocationPlan} />
            </section>
          </>
        )}
      </main>
    </div>
  )
}

export default App
