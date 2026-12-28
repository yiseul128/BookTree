import { useEffect, useRef, type MouseEvent, type ReactNode } from 'react'

type DialogProps = {
  /** ID of the heading inside the dialog that names it. */
  labelledBy: string
  /** Turn off while the user is typing, so a stray click doesn't throw away their text. */
  closeOnBackdropClick?: boolean
  onClose: () => void
  children: ReactNode
}

/** A modal pop-up. Closes with the close button, the Esc key, or a click outside the pop-up. */
export function Dialog({ labelledBy, closeOnBackdropClick = true, onClose, children }: DialogProps) {
  const dialogRef = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const dialog = dialogRef.current
    if (dialog && !dialog.open) {
      dialog.showModal()
    }
  }, [])

  // A click on the backdrop lands on the dialog element itself; clicks inside land on its content.
  function handleClick(event: MouseEvent<HTMLDialogElement>) {
    if (closeOnBackdropClick && event.target === dialogRef.current) {
      dialogRef.current.close()
    }
  }

  return (
    // The browser closes the dialog on Esc and fires "close"; the same event covers the other ways to close.
    <dialog
      ref={dialogRef}
      className="book-dialog"
      aria-labelledby={labelledBy}
      onClose={onClose}
      onClick={handleClick}
    >
      <div className="book-dialog__content">
        {children}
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
