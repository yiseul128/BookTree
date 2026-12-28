import { apiFetch } from './client'

/** A book in the user's reading tree, as returned by the API. */
export type Book = {
  id: string
  title: string
  author: string
  coverUrl: string | null
  memo: string | null
  /** 0.5 to 5 in half-star steps, or null if not rated. */
  rating: number | null
  /** The parent book's ID, or null for the root of the tree. */
  parentId: string | null
}

export function fetchBooks(signal?: AbortSignal): Promise<Book[]> {
  return apiFetch('/api/books', { signal })
}
