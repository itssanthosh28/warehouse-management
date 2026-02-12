import { memo, useMemo, useState } from 'react'
import styles from './ReallocationTable.module.css'

const SORTABLE_COLUMNS = {
  priorityScore: 'Priority Score',
  distanceSaved: 'Distance Saved',
}

const formatZone = (zone) => (zone === 'A01' ? 'Packing Station (A01)' : zone)

const formatNumber = (value) =>
  new Intl.NumberFormat('en-US', {
    maximumFractionDigits: 2,
  }).format(value)

const createMoveKey = (move, originIndex) =>
  `${move.sku}-${move.fromZone}-${move.toZone}-${originIndex}`

const ReallocationTable = memo(function ReallocationTable({ reallocationPlan }) {
  const [searchTerm, setSearchTerm] = useState('')
  const [sortBy, setSortBy] = useState('priorityScore')
  const [sortDirection, setSortDirection] = useState('desc')

  const topPriorityKeys = useMemo(() => {
    const keys = new Set()
    reallocationPlan.slice(0, 10).forEach((move, originIndex) => {
      keys.add(createMoveKey(move, originIndex))
    })
    return keys
  }, [reallocationPlan])

  const sortedRows = useMemo(() => {
    const normalizedSearch = searchTerm.trim().toLowerCase()
    const indexedPlan = reallocationPlan.map((move, originIndex) => ({ ...move, originIndex }))

    const filtered = normalizedSearch
      ? indexedPlan.filter((row) => row.sku.toLowerCase().includes(normalizedSearch))
      : indexedPlan

    const sorted = [...filtered].sort((left, right) => {
      const delta = left[sortBy] - right[sortBy]
      return sortDirection === 'desc' ? -delta : delta
    })

    return sorted
  }, [reallocationPlan, searchTerm, sortBy, sortDirection])

  const handleSort = (column) => {
    if (sortBy === column) {
      setSortDirection((prev) => (prev === 'desc' ? 'asc' : 'desc'))
      return
    }

    setSortBy(column)
    setSortDirection('desc')
  }

  return (
    <div className={styles.wrapper}>
      <div className={styles.controls}>
        <label htmlFor="sku-search" className={styles.searchLabel}>
          Search by SKU
        </label>
        <input
          id="sku-search"
          type="search"
          value={searchTerm}
          onChange={(event) => setSearchTerm(event.target.value)}
          placeholder="Type SKU"
          className={styles.searchInput}
        />
      </div>

      <div className={styles.tableContainer}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th>SKU</th>
              <th>From Zone</th>
              <th>To Zone</th>
              {Object.entries(SORTABLE_COLUMNS).map(([key, label]) => (
                <th key={key}>
                  <button type="button" className={styles.sortButton} onClick={() => handleSort(key)}>
                    {label}
                    {sortBy === key ? (
                      <span className={styles.sortIcon}>{sortDirection === 'desc' ? '?' : '?'}</span>
                    ) : null}
                  </button>
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {sortedRows.map((move) => {
              const moveKey = createMoveKey(move, move.originIndex)
              const isTopPriority = topPriorityKeys.has(moveKey)

              return (
                <tr key={moveKey} className={isTopPriority ? styles.topPriorityRow : ''}>
                  <td>{move.sku}</td>
                  <td>{formatZone(move.fromZone)}</td>
                  <td>{formatZone(move.toZone)}</td>
                  <td>{formatNumber(move.distanceSaved)}</td>
                  <td>{formatNumber(move.priorityScore)}</td>
                </tr>
              )
            })}
            {sortedRows.length === 0 ? (
              <tr>
                <td colSpan={5}>No moves found for that SKU search.</td>
              </tr>
            ) : null}
          </tbody>
        </table>
      </div>

      <p className={styles.resultSummary}>{sortedRows.length} moves shown</p>
    </div>
  )
})

export default ReallocationTable
