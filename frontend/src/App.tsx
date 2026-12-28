import { useEffect, useState } from 'react'
import { fetchBooks, type Book } from './api/books'
import { errorMessage } from './api/client'
import { BookDetailsDialog } from './book/BookDetailsDialog'
import { layoutTree, type TreeLayout } from './tree/layoutTree'
import { TreeView } from './tree/TreeView'

type LoadState =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'loaded'; layout: TreeLayout }

function App() {
  const [state, setState] = useState<LoadState>({ status: 'loading' })
  const [selectedBook, setSelectedBook] = useState<Book | null>(null)

  useEffect(() => {
    const controller = new AbortController()
    fetchBooks(controller.signal)
      // layoutTree throws if the books don't form a single tree; that's shown as an error too.
      .then((books) => setState({ status: 'loaded', layout: layoutTree(books) }))
      .catch((error: unknown) => {
        if (controller.signal.aborted) return
        setState({ status: 'error', message: errorMessage(error) })
      })
    return () => controller.abort()
  }, [])

  return (
    <div className="app">
      <header className="app-header">
        <h1>BookTree</h1>
      </header>
      <main className="tree-area">
        <TreeContent state={state} onSelectBook={setSelectedBook} />
      </main>
      {selectedBook && (
        <BookDetailsDialog key={selectedBook.id} book={selectedBook} onClose={() => setSelectedBook(null)} />
      )}
    </div>
  )
}

type TreeContentProps = {
  state: LoadState
  onSelectBook: (book: Book) => void
}

function TreeContent({ state, onSelectBook }: TreeContentProps) {
  switch (state.status) {
    case 'loading':
      return <p className="tree-message">Loading your tree…</p>
    case 'error':
      return <p className="tree-message tree-message--error">{state.message}</p>
    case 'loaded':
      if (state.layout.nodes.length === 0) {
        return <p className="tree-message">Your tree is empty. Add your first book to start it.</p>
      }
      return <TreeView layout={state.layout} onSelectBook={onSelectBook} />
  }
}

export default App
