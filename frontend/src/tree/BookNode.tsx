import { memo } from 'react'
import { Handle, Position, type NodeProps } from '@xyflow/react'
import type { BookNode as BookNodeType } from './layoutTree'

/**
 * A book on the tree: its cover with the title underneath, or just the title when there's no
 * cover. Author, memo and rating are not shown here.
 */
function BookNodeComponent({ data }: NodeProps<BookNodeType>) {
  const { book } = data

  return (
    <div className={book.coverUrl ? 'book-node' : 'book-node book-node--no-cover'}>
      {/* Branches enter a book at its bottom and leave from its top. Handles are invisible. */}
      <Handle type="target" position={Position.Bottom} className="book-node__handle" isConnectable={false} />
      {book.coverUrl && <img className="book-node__cover" src={book.coverUrl} alt="" draggable={false} />}
      <span className="book-node__title" title={book.title}>
        {book.title}
      </span>
      <Handle type="source" position={Position.Top} className="book-node__handle" isConnectable={false} />
      {book.parentId === null && <div className="book-node__trunk" aria-hidden="true" />}
    </div>
  )
}

export const BookNode = memo(BookNodeComponent)
