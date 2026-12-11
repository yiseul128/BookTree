import { ReactFlow, type EdgeTypes, type NodeOrigin, type NodeTypes } from '@xyflow/react'
import '@xyflow/react/dist/style.css'
import { BookNode } from './BookNode'
import { BranchEdge } from './BranchEdge'
import type { TreeLayout } from './layoutTree'

/** Positions are the bottom centre of each book, so the tree "stands" on each level. */
const NODE_ORIGIN: NodeOrigin = [0.5, 1]

// Defined outside the component so React Flow doesn't see new types on every render.
const NODE_TYPES: NodeTypes = { book: BookNode }
const EDGE_TYPES: EdgeTypes = { branch: BranchEdge }

type TreeViewProps = {
  layout: TreeLayout
}

export function TreeView({ layout }: TreeViewProps) {
  return (
    <ReactFlow
      nodes={layout.nodes}
      edges={layout.edges}
      nodeTypes={NODE_TYPES}
      edgeTypes={EDGE_TYPES}
      nodeOrigin={NODE_ORIGIN}
      nodesDraggable={false}
      nodesConnectable={false}
      fitView
    />
  )
}
