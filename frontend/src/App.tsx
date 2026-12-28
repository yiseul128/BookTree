import { useEffect, useState } from 'react'
import { fetchBooks, type Book } from './api/books'
import { errorMessage } from './api/client'
import { AddFirstBookDialog } from './book/AddFirstBookDialog'
import { BookDetailsDialog } from './book/BookDetailsDialog'
import { layoutTree, type TreeLayout } from './tree/layoutTree'
import { TreeView } from './tree/TreeView'

type LoadState =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'loaded'; books: Book[]; layout: TreeLayout }

/** Never throws: a failed load is shown in place of the tree, even right after a successful save. */
async function loadTree(signal?: AbortSignal): Promise<LoadState> {
  try {
    const books = await fetchBooks(signal)
    // layoutTree throws if the books don't form a single tree; that's shown as an error too.
    return { status: 'loaded', books, layout: layoutTree(books) }
  } catch (error) {
    return { status: 'error', message: errorMessage(error) }
  }
}

function App() {
  const [state, setState] = useState<LoadState>({ status: 'loading' })
  const [selectedBookId, setSelectedBookId] = useState<string | null>(null)
  const [addingFirstBook, setAddingFirstBook] = useState(false)

  useEffect(() => {
    const controller = new AbortController()
    void loadTree(controller.signal).then((loaded) => {
      if (!controller.signal.aborted) setState(loaded)
    })
    return () => controller.abort()
  }, [])

  async function reloadTree() {
    setState(await loadTree())
  }

  const books = state.status === 'loaded' ? state.books : []
  // Looked up by ID, so the pop-up shows the new details after an edit.
  const selectedBook = books.find((book) => book.id === selectedBookId)

  return (
    <div className="app">
      <header className="app-header">
        <h1>BookTree</h1>
      </header>
      <main className="tree-area">
        <TreeContent
          state={state}
          onSelectBook={(book) => setSelectedBookId(book.id)}
          onAddFirstBook={() => setAddingFirstBook(true)}
        />
      </main>
      {selectedBook && (
        <BookDetailsDialog
          key={selectedBook.id}
          book={selectedBook}
          books={books}
          onChanged={reloadTree}
          onClose={() => setSelectedBookId(null)}
        />
      )}
      {addingFirstBook && <AddFirstBookDialog onAdded={reloadTree} onClose={() => setAddingFirstBook(false)} />}
    </div>
  )
}

type TreeContentProps = {
  state: LoadState
  onSelectBook: (book: Book) => void
  onAddFirstBook: () => void
}

function TreeContent({ state, onSelectBook, onAddFirstBook }: TreeContentProps) {
  switch (state.status) {
    case 'loading':
      return <p className="tree-message">Loading your tree…</p>
    case 'error':
      return (
        <p className="tree-message tree-message--error" role="alert">
          {state.message}
        </p>
      )
    case 'loaded':
      if (state.books.length === 0) {
        return (
          <div className="tree-message">
            <p>Your tree is empty. Add your first book to start it.</p>
            <button type="button" className="button button--primary" onClick={onAddFirstBook}>
              Add your first book
            </button>
          </div>
        )
      }
      return <TreeView layout={state.layout} onSelectBook={onSelectBook} />
  }
}

export default App
