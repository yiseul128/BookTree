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

export function fetchBooks(signal?: AbortSignal): Promise<Book[]> {
  return apiFetch('/api/books', { signal })
}
