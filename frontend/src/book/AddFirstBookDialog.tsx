import { addBook, type BookDetails } from '../api/books'
import { BookForm } from './BookForm'
import { Dialog } from './Dialog'

type AddFirstBookDialogProps = {
  /** Reloads the tree after the book is added. */
  onAdded: () => Promise<void>
  onClose: () => void
}

/** Pop-up for adding the first book, which becomes the root of the tree. */
export function AddFirstBookDialog({ onAdded, onClose }: AddFirstBookDialogProps) {
  async function handleSubmit(details: BookDetails) {
    await addBook(details, null)
    await onAdded()
    onClose()
  }

  return (
    <Dialog labelledBy="add-first-title" closeOnBackdropClick={false} onClose={onClose}>
      <div className="book-dialog__details">
        <h2 id="add-first-title" className="book-dialog__title">
          Add your first book
        </h2>
        <BookForm submitLabel="Add book" onSubmit={handleSubmit} onCancel={onClose} />
      </div>
    </Dialog>
  )
}
