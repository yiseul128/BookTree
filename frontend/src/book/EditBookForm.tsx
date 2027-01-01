import { useState } from 'react'
import { removeCover, updateBook, uploadCover, type Book, type BookDetails } from '../api/books'
import { BookForm } from './BookForm'
import { CoverField, type CoverChange } from './CoverField'

type EditBookFormProps = {
  book: Book
  /** Reloads the tree after a change. */
  onChanged: () => Promise<void>
  /** Called when everything is saved. */
  onSaved: () => void
  onCancel: () => void
}

/** Edits a book's details and its cover image. */
export function EditBookForm({ book, onChanged, onSaved, onCancel }: EditBookFormProps) {
  const [coverChange, setCoverChange] = useState<CoverChange>({ type: 'keep' })

  async function handleSubmit(details: BookDetails) {
    await updateBook(book.id, details)
    try {
      await saveCover(book.id, coverChange)
    } finally {
      // Even if the cover fails, the details were saved and the tree should show them.
      await onChanged()
    }
    onSaved()
  }

  return (
    <BookForm initial={book} submitLabel="Save" onSubmit={handleSubmit} onCancel={onCancel}>
      <CoverField savedCoverUrl={book.coverUrl} change={coverChange} onChange={setCoverChange} />
    </BookForm>
  )
}

async function saveCover(bookId: string, change: CoverChange): Promise<void> {
  switch (change.type) {
    case 'keep':
      return
    case 'replace':
      await uploadCover(bookId, change.file)
      return
    case 'remove':
      await removeCover(bookId)
  }
}
