import { useEffect, useId, useRef, useState, type ChangeEvent } from 'react'

const COVER_TYPES = ['image/jpeg', 'image/png', 'image/webp']
/** The backend enforces the same limit (spring.servlet.multipart.max-file-size). */
const MAX_COVER_MB = 5

/** What saving the form will do to the book's cover. */
export type CoverChange = { type: 'keep' } | { type: 'replace'; file: File } | { type: 'remove' }

type CoverFieldProps = {
  /** The book's saved cover, or null if it has none. */
  savedCoverUrl: string | null
  change: CoverChange
  onChange: (change: CoverChange) => void
}

/** Lets the user choose, replace or remove a cover image. Nothing is uploaded until the form is saved. */
export function CoverField({ savedCoverUrl, change, onChange }: CoverFieldProps) {
  const labelId = useId()
  const inputRef = useRef<HTMLInputElement>(null)
  const [error, setError] = useState<string | null>(null)

  const hasCover = change.type === 'replace' || (change.type === 'keep' && savedCoverUrl !== null)

  function handleFileChosen(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    // Cleared so that choosing the same file again still fires a change event.
    event.target.value = ''
    if (!file) return
    const problem = findProblem(file)
    setError(problem)
    if (!problem) onChange({ type: 'replace', file })
  }

  function handleRemove() {
    setError(null)
    // Without a saved cover there is nothing to remove, only a chosen file to forget.
    onChange(savedCoverUrl ? { type: 'remove' } : { type: 'keep' })
  }

  return (
    <div className="cover-field" role="group" aria-labelledby={labelId}>
      {change.type === 'replace' && <ChosenImage file={change.file} />}
      {change.type === 'keep' && savedCoverUrl && (
        <img className="cover-field__image" src={savedCoverUrl} alt="Current cover" />
      )}
      <div className="cover-field__controls">
        <span id={labelId} className="cover-field__label">
          Cover image
        </span>
        <div className="cover-field__buttons">
          <button type="button" className="button" onClick={() => inputRef.current?.click()}>
            {hasCover ? 'Replace' : 'Choose image'}
          </button>
          {hasCover && (
            <button type="button" className="button" onClick={handleRemove}>
              Remove
            </button>
          )}
        </div>
        <span className="cover-field__hint">JPEG, PNG or WebP, up to {MAX_COVER_MB} MB</span>
        {error && (
          <span className="form-error" role="alert">
            {error}
          </span>
        )}
      </div>
      <input
        ref={inputRef}
        type="file"
        accept={COVER_TYPES.join(',')}
        aria-labelledby={labelId}
        hidden
        onChange={handleFileChosen}
      />
    </div>
  )
}

/** Checked here as well as on the server, so the user finds out before uploading. */
function findProblem(file: File): string | null {
  if (!COVER_TYPES.includes(file.type)) {
    return 'The cover must be a JPEG, PNG or WebP image.'
  }
  if (file.size > MAX_COVER_MB * 1024 * 1024) {
    return `The file is too large. It can be up to ${MAX_COVER_MB} MB.`
  }
  return null
}

/** Shows a file from the user's computer that hasn't been uploaded yet. */
function ChosenImage({ file }: { file: File }) {
  const imageRef = useRef<HTMLImageElement>(null)

  useEffect(() => {
    const url = URL.createObjectURL(file)
    if (imageRef.current) imageRef.current.src = url
    return () => URL.revokeObjectURL(url)
  }, [file])

  return <img ref={imageRef} className="cover-field__image" alt="New cover" />
}
