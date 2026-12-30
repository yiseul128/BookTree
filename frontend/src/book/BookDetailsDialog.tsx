import { useState } from 'react'
import { addBook, updateBook, type Book, type BookDetails } from '../api/books'
import { BookForm } from './BookForm'
import { DeleteBookForm } from './DeleteBookForm'
import { Dialog } from './Dialog'
import { StarRating } from './StarRating'

type Mode = 'view' | 'edit' | 'add-branch' | 'delete'

type BookDetailsDialogProps = {
  book: Book
  /** All books in the tree, including this one. */
  books: Book[]
  /** Reloads the tree after a change. */
  onChanged: () => Promise<void>
  /** Starts picking a new parent for the book on the tree. */
  onMove: () => void
  onClose: () => void
}

/** Pop-up with a book's details, where the user can also edit, move or delete it, or add a branch to it. */
export function BookDetailsDialog({ book, books, onChanged, onMove, onClose }: BookDetailsDialogProps) {
  const [mode, setMode] = useState<Mode>('view')
  const showDetails = () => setMode('view')

  async function saveEdit(details: BookDetails) {
    await updateBook(book.id, details)
    await onChanged()
    showDetails()
  }

  async function saveBranch(details: BookDetails) {
    await addBook(details, book.id)
    await onChanged()
    onClose()
  }

  async function finishDelete() {
    await onChanged()
    onClose()
  }

  return (
    <Dialog labelledBy="book-dialog-title" closeOnBackdropClick={mode === 'view'} onClose={onClose}>
      {mode === 'view' && book.coverUrl && <img className="book-dialog__cover" src={book.coverUrl} alt="" />}
      <div className="book-dialog__details">
        <h2 id="book-dialog-title" className="book-dialog__title">
          {heading(mode, book)}
        </h2>
        {mode === 'view' && <DetailsView book={book} onChangeMode={setMode} onMove={onMove} />}
        {mode === 'edit' && (
          <BookForm initial={book} submitLabel="Save" onSubmit={saveEdit} onCancel={showDetails} />
        )}
        {mode === 'add-branch' && (
          <BookForm submitLabel="Add book" onSubmit={saveBranch} onCancel={showDetails} />
        )}
        {mode === 'delete' && (
          <DeleteBookForm book={book} books={books} onDeleted={finishDelete} onCancel={showDetails} />
        )}
      </div>
    </Dialog>
  )
}

function heading(mode: Mode, book: Book): string {
  switch (mode) {
    case 'view':
      return book.title
    case 'edit':
      return 'Edit book'
    case 'add-branch':
      return `Add a branch to “${book.title}”`
    case 'delete':
      return `Delete “${book.title}”?`
  }
}

type DetailsViewProps = {
  book: Book
  onChangeMode: (mode: Mode) => void
  onMove: () => void
}

/** The book's details. The ones it doesn't have (rating, memo) are left out. */
function DetailsView({ book, onChangeMode, onMove }: DetailsViewProps) {
  const isRoot = book.parentId === null

  return (
    <>
      <p className="book-dialog__author">{book.author}</p>
      {book.rating !== null && <StarRating rating={book.rating} />}
      {book.memo && <p className="book-dialog__memo">{book.memo}</p>}
      <div className="dialog-actions">
        <button type="button" className="button" onClick={() => onChangeMode('delete')}>
          Delete
        </button>
        {/* The root can't be moved. */}
        {!isRoot && (
          <button type="button" className="button" onClick={onMove}>
            Move
          </button>
        )}
        <button type="button" className="button" onClick={() => onChangeMode('edit')}>
          Edit
        </button>
        <button type="button" className="button button--primary" onClick={() => onChangeMode('add-branch')}>
          Add branch
        </button>
      </div>
    </>
  )
}
