import { memo, useMemo } from 'react'
import styles from './DailyBatchAccordion.module.css'

const formatZone = (zone) => (zone === 'A01' ? 'Packing Station (A01)' : zone)

const formatNumber = (value) =>
  new Intl.NumberFormat('en-US', {
    maximumFractionDigits: 2,
  }).format(value)

const DailyBatchAccordion = memo(function DailyBatchAccordion({ dailyBatches }) {
  const batchSummaries = useMemo(
    () =>
      dailyBatches.map((dayMoves, index) => {
        const totalDistanceSaved = dayMoves.reduce((sum, move) => sum + move.distanceSaved, 0)

        return {
          dayIndex: index + 1,
          moves: dayMoves,
          moveCount: dayMoves.length,
          totalDistanceSaved,
        }
      }),
    [dailyBatches],
  )

  if (!batchSummaries.length) {
    return <p className={styles.empty}>No daily batches available.</p>
  }

  return (
    <div className={styles.wrapper}>
      {batchSummaries.map((batch) => (
        <details key={batch.dayIndex} className={styles.batchItem} open={batch.dayIndex === 1}>
          <summary className={styles.summary}>
            <span>Day {batch.dayIndex}</span>
            <span>{batch.moveCount} moves</span>
            <span>{formatNumber(batch.totalDistanceSaved)} total distance saved</span>
          </summary>

          <div className={styles.tableContainer}>
            <table className={styles.table}>
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>From Zone</th>
                  <th>To Zone</th>
                  <th>Distance Saved</th>
                  <th>Priority Score</th>
                </tr>
              </thead>
              <tbody>
                {batch.moves.map((move, rowIndex) => (
                  <tr key={`${move.sku}-${batch.dayIndex}-${rowIndex}`}>
                    <td>{move.sku}</td>
                    <td>{formatZone(move.fromZone)}</td>
                    <td>{formatZone(move.toZone)}</td>
                    <td>{formatNumber(move.distanceSaved)}</td>
                    <td>{formatNumber(move.priorityScore)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </details>
      ))}
    </div>
  )
})

export default DailyBatchAccordion
