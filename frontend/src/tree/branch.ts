import type { Book } from '../api/books'

/** The IDs of all the books in a branch, including the book it starts from. */
export function branchIds(topId: string, books: Book[]): Set<string> {
  const ids = new Set([topId])
  // A Set also visits the IDs added while looping over it, so this reaches every level.
  for (const id of ids) {
    for (const book of books) {
      if (book.parentId === id) ids.add(book.id)
    }
  }
  return ids
}
