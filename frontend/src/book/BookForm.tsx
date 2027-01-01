import { useId, useState, type FormEvent, type ReactNode } from 'react'
import type { BookDetails } from '../api/books'
import { ApiError, errorMessage } from '../api/client'

const RATINGS = [0.5, 1, 1.5, 2, 2.5, 3, 3.5, 4, 4.5, 5]

type BookFormProps = {
  /** Details to start from when editing; leave out for a new book. */
  initial?: BookDetails
  submitLabel: string
  /** Saves the details. If it throws, the form stays open and shows the error. */
  onSubmit: (details: BookDetails) => Promise<void>
  onCancel: () => void
  /** Extra fields, shown below the details. */
  children?: ReactNode
}

/** The fields for a book's details, used for both adding and editing. */
export function BookForm({ initial, submitLabel, onSubmit, onCancel, children }: BookFormProps) {
  const [title, setTitle] = useState(initial?.title ?? '')
  const [author, setAuthor] = useState(initial?.author ?? '')
  const [rating, setRating] = useState(initial?.rating?.toString() ?? '')
  const [memo, setMemo] = useState(initial?.memo ?? '')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<unknown>(null)

  const fieldErrors = error instanceof ApiError ? error.fieldErrors : {}

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    setError(null)
    try {
      await onSubmit({ title, author, memo: memo || null, rating: rating ? Number(rating) : null })
    } catch (submitError) {
      setError(submitError)
    } finally {
      setSaving(false)
    }
  }

  return (
    // The server validates, so its messages are shown instead of the browser's.
    <form className="book-form" onSubmit={handleSubmit} noValidate>
      <Field label="Title" error={fieldErrors.title}>
        {(props) => <input {...props} value={title} onChange={(e) => setTitle(e.target.value)} autoFocus required />}
      </Field>
      <Field label="Author" error={fieldErrors.author}>
        {(props) => <input {...props} value={author} onChange={(e) => setAuthor(e.target.value)} required />}
      </Field>
      <Field label="Rating" error={fieldErrors.rating}>
        {(props) => (
          <select {...props} value={rating} onChange={(e) => setRating(e.target.value)}>
            <option value="">Not rated</option>
            {RATINGS.map((value) => (
              <option key={value} value={value}>
                {value} ★
              </option>
            ))}
          </select>
        )}
      </Field>
      <Field label="Memo" error={fieldErrors.memo}>
        {(props) => <textarea {...props} rows={4} value={memo} onChange={(e) => setMemo(e.target.value)} />}
      </Field>
      {children}
      {error !== null && (
        <p className="form-error" role="alert">
          {errorMessage(error)}
        </p>
      )}
      <div className="dialog-actions">
        <button type="button" className="button" onClick={onCancel} disabled={saving}>
          Cancel
        </button>
        <button type="submit" className="button button--primary" disabled={saving}>
          {saving ? 'Saving…' : submitLabel}
        </button>
      </div>
    </form>
  )
}

type ControlProps = {
  id: string
  'aria-invalid': boolean
  'aria-describedby': string | undefined
}

type FieldProps = {
  label: string
  error: string | undefined
  /** Renders the input with the props that tie it to its label and error. */
  children: (props: ControlProps) => ReactNode
}

function Field({ label, error, children }: FieldProps) {
  const id = useId()
  const errorId = `${id}-error`

  return (
    <div className="form-field">
      <label htmlFor={id}>{label}</label>
      {children({ id, 'aria-invalid': !!error, 'aria-describedby': error ? errorId : undefined })}
      {error && (
        <span id={errorId} className="form-error">
          {error}
        </span>
      )}
    </div>
  )
}
