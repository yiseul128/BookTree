import { ReactFlow, type NodeOrigin } from '@xyflow/react'
import '@xyflow/react/dist/style.css'
import type { TreeLayout } from './layoutTree'

/** Positions are the bottom centre of each book, so the tree "stands" on each level. */
const NODE_ORIGIN: NodeOrigin = [0.5, 1]

type TreeViewProps = {
  layout: TreeLayout
}

export function TreeView({ layout }: TreeViewProps) {
  return (
    <ReactFlow
      nodes={layout.nodes}
      edges={layout.edges}
      nodeOrigin={NODE_ORIGIN}
      nodesDraggable={false}
      nodesConnectable={false}
      fitView
    />
  )
}
