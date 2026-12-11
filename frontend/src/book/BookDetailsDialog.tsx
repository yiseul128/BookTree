import { useEffect, useRef, type MouseEvent } from 'react'
import type { Book } from '../api/books'
import { StarRating } from './StarRating'

type BookDetailsDialogProps = {
  book: Book
  onClose: () => void
}

/**
 * Read-only pop-up with a book's details. Closes with the close button, the Esc key, or a click
 * outside the pop-up. Sections the book doesn't have (cover, rating, memo) are left out.
 */
export function BookDetailsDialog({ book, onClose }: BookDetailsDialogProps) {
  const dialogRef = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const dialog = dialogRef.current
    if (dialog && !dialog.open) {
      dialog.showModal()
    }
  }, [])

  // A click on the backdrop lands on the <dialog> element itself; clicks inside land on its content.
  function handleClick(event: MouseEvent<HTMLDialogElement>) {
    if (event.target === dialogRef.current) {
      dialogRef.current.close()
    }
  }

  return (
    // The browser closes the dialog on Esc and fires "close"; the same event covers the other ways to close.
    <dialog
      ref={dialogRef}
      className="book-dialog"
      aria-labelledby="book-dialog-title"
      onClose={onClose}
      onClick={handleClick}
    >
      <div className="book-dialog__content">
        {book.coverUrl && <img className="book-dialog__cover" src={book.coverUrl} alt="" />}
        <div className="book-dialog__details">
          <h2 id="book-dialog-title" className="book-dialog__title">
            {book.title}
          </h2>
          <p className="book-dialog__author">{book.author}</p>
          {book.rating !== null && <StarRating rating={book.rating} />}
          {book.memo && <p className="book-dialog__memo">{book.memo}</p>}
        </div>
        <button
          type="button"
          className="book-dialog__close"
          aria-label="Close"
          onClick={() => dialogRef.current?.close()}
        >
          ×
        </button>
      </div>
    </dialog>
  )
}
