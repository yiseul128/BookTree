import { useState } from 'react'
import { moveBook } from '../api/books'
import { errorMessage } from '../api/client'

/** State for moving a book: which book is being moved while the user picks its new parent. */
export function useMoveBook(reloadTree: () => Promise<void>) {
  const [movingBookId, setMovingBookId] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)

  function start(bookId: string) {
    setError(null)
    setMovingBookId(bookId)
  }

  function cancel() {
    setMovingBookId(null)
  }

  /** Moves the book. If that fails, the user stays in pick mode and can choose another parent. */
  async function moveUnder(parentId: string) {
    if (movingBookId === null || saving) return
    setSaving(true)
    setError(null)
    try {
      await moveBook(movingBookId, parentId)
      await reloadTree()
      setMovingBookId(null)
    } catch (moveError) {
      setError(errorMessage(moveError))
    } finally {
      setSaving(false)
    }
  }

  return { movingBookId, saving, error, start, cancel, moveUnder }
}
