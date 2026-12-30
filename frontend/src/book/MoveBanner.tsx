import { useEffect } from 'react'
import type { Book } from '../api/books'

type MoveBannerProps = {
  /** The book being moved. */
  book: Book
  saving: boolean
  error: string | null
  onCancel: () => void
}

/**
 * Shown in the header while the user picks a new parent, so it never covers a book. The Esc key
 * cancels, like the button.
 */
export function MoveBanner({ book, saving, error, onCancel }: MoveBannerProps) {
  useEffect(() => {
    // Once the move has been sent it can't be cancelled.
    if (saving) return
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') onCancel()
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [saving, onCancel])

  return (
    <div className="move-banner">
      <div>
        <p className="move-banner__text" role="status">
          {saving ? 'Moving…' : `Click the book to move “${book.title}” under.`}
        </p>
        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}
      </div>
      <button type="button" className="button" onClick={onCancel} disabled={saving}>
        Cancel
      </button>
    </div>
  )
}
