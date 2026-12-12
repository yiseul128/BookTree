import { memo } from 'react'
import { BaseEdge, getBezierPath, type EdgeProps } from '@xyflow/react'
import type { BranchEdge as BranchEdgeType } from './layoutTree'

const TRUNK_WIDTH = 6
const TWIG_WIDTH = 1.5
const THINNING_PER_LEVEL = 1.1

/** A curved branch between a book and the book above it. Branches get thinner higher up the tree. */
function BranchEdgeComponent({
  id,
  sourceX,
  sourceY,
  targetX,
  targetY,
  sourcePosition,
  targetPosition,
  data,
}: EdgeProps<BranchEdgeType>) {
  const [path] = getBezierPath({ sourceX, sourceY, sourcePosition, targetX, targetY, targetPosition })
  const depth = data?.depth ?? 0
  const width = Math.max(TWIG_WIDTH, TRUNK_WIDTH - depth * THINNING_PER_LEVEL)

  return <BaseEdge id={id} path={path} className="branch-edge" style={{ strokeWidth: width }} />
}

export const BranchEdge = memo(BranchEdgeComponent)
