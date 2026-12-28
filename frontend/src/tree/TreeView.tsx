import { useEffect, useMemo, useState } from 'react'
import {
  Controls,
  ReactFlow,
  type CoordinateExtent,
  type EdgeTypes,
  type FitViewOptions,
  type NodeOrigin,
  type NodeTypes,
  type ReactFlowInstance,
} from '@xyflow/react'
import '@xyflow/react/dist/style.css'
import type { Book } from '../api/books'
import { BookNode } from './BookNode'
import { BranchEdge } from './BranchEdge'
import {
  LEVEL_HEIGHT,
  type BookNode as BookNodeType,
  type BranchEdge as BranchEdgeType,
  type TreeLayout,
} from './layoutTree'

/** Positions are the bottom centre of each book, so the tree "stands" on each level. */
const NODE_ORIGIN: NodeOrigin = [0.5, 1]

// Defined outside the component so React Flow doesn't see new types on every render.
const NODE_TYPES: NodeTypes = { book: BookNode }
const EDGE_TYPES: EdgeTypes = { branch: BranchEdge }

const MIN_ZOOM = 0.2
const MAX_ZOOM = 2
const FIT_VIEW_OPTIONS: FitViewOptions = { padding: 0.15, maxZoom: 1.2 }

const REFIT_DURATION_MS = 300

/** How far past the tree's edges the user can pan, in tree coordinates. */
const PAN_MARGIN = 800

type TreeViewProps = {
  layout: TreeLayout
  onSelectBook: (book: Book) => void
}

export function TreeView({ layout, onSelectBook }: TreeViewProps) {
  const panLimits = useMemo(() => panExtent(layout.nodes), [layout.nodes])
  const [flow, setFlow] = useState<ReactFlowInstance<BookNodeType, BranchEdgeType> | null>(null)

  // Show the whole tree again when books are added or deleted, so a new book is never off-screen.
  // Editing a book keeps the same IDs, so the user's pan and zoom stay as they are.
  const bookIds = layout.nodes.map((node) => node.id).join()
  useEffect(() => {
    void flow?.fitView({ ...FIT_VIEW_OPTIONS, duration: REFIT_DURATION_MS })
  }, [flow, bookIds])

  return (
    <ReactFlow<BookNodeType, BranchEdgeType>
      onInit={setFlow}
      onNodeClick={(_, node) => onSelectBook(node.data.book)}
      nodes={layout.nodes}
      edges={layout.edges}
      nodeTypes={NODE_TYPES}
      edgeTypes={EDGE_TYPES}
      nodeOrigin={NODE_ORIGIN}
      nodesDraggable={false}
      nodesConnectable={false}
      fitView
      fitViewOptions={FIT_VIEW_OPTIONS}
      minZoom={MIN_ZOOM}
      maxZoom={MAX_ZOOM}
      translateExtent={panLimits}
    >
      <Controls showInteractive={false} fitViewOptions={FIT_VIEW_OPTIONS} />
    </ReactFlow>
  )
}

/** The area the user can pan around: the tree's bounds plus a generous margin. */
function panExtent(nodes: BookNodeType[]): CoordinateExtent {
  const xs = nodes.map((node) => node.position.x)
  const ys = nodes.map((node) => node.position.y)
  return [
    [Math.min(...xs) - PAN_MARGIN, Math.min(...ys) - LEVEL_HEIGHT - PAN_MARGIN],
    [Math.max(...xs) + PAN_MARGIN, Math.max(...ys) + PAN_MARGIN],
  ]
}
