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

/** The details of a book that the user types in. */
export type BookDetails = Pick<Book, 'title' | 'author' | 'memo' | 'rating'>

/** Adds a book under parentId, or as the root of an empty tree if parentId is null. */
export function addBook(details: BookDetails, parentId: string | null): Promise<Book> {
  return apiFetch('/api/books', { method: 'POST', body: { ...details, parentId } })
}

export function updateBook(id: string, details: BookDetails): Promise<Book> {
  return apiFetch(`/api/books/${id}`, { method: 'PUT', body: details })
}

/** Sets a book's cover image, replacing any existing one. */
export function uploadCover(id: string, file: File): Promise<Book> {
  const form = new FormData()
  form.append('file', file)
  return apiFetch(`/api/books/${id}/cover`, { method: 'PUT', body: form })
}

export function removeCover(id: string): Promise<void> {
  return apiFetch(`/api/books/${id}/cover`, { method: 'DELETE' })
}

/** Moves a book, with its whole branch, under another book. */
export function moveBook(id: string, parentId: string): Promise<Book> {
  return apiFetch(`/api/books/${id}/parent`, { method: 'PUT', body: { parentId } })
}

/**
 * Deletes a book but keeps the ones below it: the successor, one of its children, takes its place.
 * successorId may be null if the book has no children.
 */
export function deleteBookKeepingBranch(id: string, successorId: string | null): Promise<void> {
  const params = new URLSearchParams({ mode: 'KEEP_BRANCH' })
  if (successorId) params.set('successorId', successorId)
  return apiFetch(`/api/books/${id}?${params}`, { method: 'DELETE' })
}

/** Deletes a book and every book below it. */
export function deleteBranch(id: string): Promise<void> {
  return apiFetch(`/api/books/${id}?mode=DELETE_BRANCH`, { method: 'DELETE' })
}

export function fetchBooks(signal?: AbortSignal): Promise<Book[]> {
  return apiFetch('/api/books', { signal })
}
