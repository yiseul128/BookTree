import { useEffect, useState } from 'react'
import { fetchBooks } from './api/books'
import { layoutTree, type TreeLayout } from './tree/layoutTree'
import { TreeView } from './tree/TreeView'

type LoadState =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'loaded'; layout: TreeLayout }

function App() {
  const [state, setState] = useState<LoadState>({ status: 'loading' })

  useEffect(() => {
    const controller = new AbortController()
    fetchBooks(controller.signal)
      // layoutTree throws if the books don't form a single tree; that's shown as an error too.
      .then((books) => setState({ status: 'loaded', layout: layoutTree(books) }))
      .catch((error: unknown) => {
        if (controller.signal.aborted) return
        setState({ status: 'error', message: error instanceof Error ? error.message : String(error) })
      })
    return () => controller.abort()
  }, [])

  return (
    <div className="app">
      <header className="app-header">
        <h1>BookTree</h1>
      </header>
      <main className="tree-area">
        <TreeContent state={state} />
      </main>
    </div>
  )
}

function TreeContent({ state }: { state: LoadState }) {
  switch (state.status) {
    case 'loading':
      return <p className="tree-message">Loading your tree…</p>
    case 'error':
      return <p className="tree-message tree-message--error">{state.message}</p>
    case 'loaded':
      if (state.layout.nodes.length === 0) {
        return <p className="tree-message">Your tree is empty. Add your first book to start it.</p>
      }
      return <TreeView layout={state.layout} />
  }
}

export default App
