import { useState, type FormEvent } from 'react'
import { deleteBookKeepingBranch, deleteBranch, type Book } from '../api/books'
import { errorMessage } from '../api/client'

type DeleteBookFormProps = {
  book: Book
  /** All books in the tree, to find the ones this deletion affects. */
  books: Book[]
  onDeleted: () => Promise<void>
  onCancel: () => void
}

/**
 * Confirms deleting a book. If other books branch off it, the user chooses whether to keep them,
 * and which one takes the deleted book's place.
 */
export function DeleteBookForm({ book, books, onDeleted, onCancel }: DeleteBookFormProps) {
  const children = books.filter((other) => other.parentId === book.id)
  const branchSize = countBranch(book.id, books)

  const [keepBranch, setKeepBranch] = useState(true)
  // With one child there is nothing to choose; with several, the user has to pick.
  const [successorId, setSuccessorId] = useState(children.length === 1 ? children[0].id : '')
  const [deleting, setDeleting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const deleteCount = keepBranch ? 1 : branchSize
  const needsSuccessor = keepBranch && children.length > 0 && !successorId

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setDeleting(true)
    setError(null)
    try {
      await (keepBranch ? deleteBookKeepingBranch(book.id, successorId || null) : deleteBranch(book.id))
      await onDeleted()
    } catch (deleteError) {
      setError(errorMessage(deleteError))
    } finally {
      setDeleting(false)
    }
  }

  return (
    <form className="book-form" onSubmit={handleSubmit}>
      {children.length > 0 && (
        <fieldset className="delete-options">
          <legend>What should happen to the books above it?</legend>
          <label>
            <input type="radio" name="mode" checked={keepBranch} onChange={() => setKeepBranch(true)} />
            Keep the branch
          </label>
          {keepBranch && (
            <SuccessorChoice options={children} successorId={successorId} onChoose={setSuccessorId} />
          )}
          <label>
            <input type="radio" name="mode" checked={!keepBranch} onChange={() => setKeepBranch(false)} />
            Delete the whole branch ({branchSize} books)
          </label>
        </fieldset>
      )}
      <p className="delete-warning">
        {deleteCount === 1 ? '1 book' : `${deleteCount} books`} will be deleted. This can’t be undone.
      </p>
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      <div className="dialog-actions">
        <button type="button" className="button" onClick={onCancel} disabled={deleting}>
          Cancel
        </button>
        <button type="submit" className="button button--danger" disabled={deleting || needsSuccessor}>
          {deleting ? 'Deleting…' : 'Delete'}
        </button>
      </div>
    </form>
  )
}

type SuccessorChoiceProps = {
  options: Book[]
  successorId: string
  onChoose: (id: string) => void
}

function SuccessorChoice({ options, successorId, onChoose }: SuccessorChoiceProps) {
  if (options.length === 1) {
    return <p className="delete-options__detail">“{options[0].title}” takes its place.</p>
  }
  return (
    <div className="form-field delete-options__detail">
      <label htmlFor="successor">Which book takes its place? The others will branch off it.</label>
      <select id="successor" value={successorId} onChange={(e) => onChoose(e.target.value)}>
        <option value="" disabled>
          Choose a book
        </option>
        {options.map((option) => (
          <option key={option.id} value={option.id}>
            {option.title}
          </option>
        ))}
      </select>
    </div>
  )
}

/** How many books a branch has, including the book it starts from. */
function countBranch(id: string, books: Book[]): number {
  return books
    .filter((book) => book.parentId === id)
    .reduce((total, child) => total + countBranch(child.id, books), 1)
}
