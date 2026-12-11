import { stratify, tree } from 'd3-hierarchy'
import type { Edge, Node } from '@xyflow/react'
import type { Book } from '../api/books'

/** Horizontal distance between neighbouring books. */
export const HORIZONTAL_SPACING = 150
/** Vertical distance between tree levels. */
export const LEVEL_HEIGHT = 230

export type BookNode = Node<{ book: Book }, 'book'>
/** depth: how far the branch's lower end is from the root (0 = leaves the root). */
export type BranchEdge = Edge<{ depth: number }, 'branch'>
export type TreeLayout = { nodes: BookNode[]; edges: BranchEdge[] }

/**
 * Turns the flat list of books (linked by parentId) into positioned React Flow nodes and edges.
 *
 * The tree grows upward: the root is at the bottom and each level sits higher than the one
 * before. Node positions are the bottom centre of each book (use nodeOrigin [0.5, 1]), so books of
 * different heights all stand on their level.
 *
 * Throws if the books don't form a single tree (no root, several roots, or a missing parent).
 */
export function layoutTree(books: Book[]): TreeLayout {
  if (books.length === 0) {
    return { nodes: [], edges: [] }
  }

  const root = stratify<Book>()
    .id((book) => book.id)
    .parentId((book) => book.parentId)(books)

  tree<Book>()
    .nodeSize([HORIZONTAL_SPACING, LEVEL_HEIGHT])
    .separation((a, b) => (a.parent === b.parent ? 1 : 1.25))(root)

  const nodes: BookNode[] = root.descendants().map((d) => ({
    id: d.data.id,
    type: 'book',
    position: { x: d.x ?? 0, y: -(d.y ?? 0) },
    data: { book: d.data },
  }))

  const edges: BranchEdge[] = root.links().map((link) => ({
    id: `${link.source.data.id}->${link.target.data.id}`,
    type: 'branch',
    source: link.source.data.id,
    target: link.target.data.id,
    data: { depth: link.source.depth },
  }))

  return { nodes, edges }
}
