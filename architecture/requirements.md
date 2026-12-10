# BookTree: Requirements

**Status:** Draft. Requirements and design are being clarified.
**Last updated:** 2026-12-09

## 1. Concept

BookTree is a web app that records a person's reading history as a **tree**, not a linear to-read list. Each book can branch into other books that share a topic, genre, idea or vibe with it. The user builds a visual tree of their reading journey over time.

## 2. MVP scope

### In scope

- A home page that shows the user's reading tree
- Adding, viewing and editing books in the tree
- Adding a book as a branch off an existing book
- A simple visual style and color scheme

### Deferred (not in MVP)

- User accounts and authentication
- Sharing trees between users
- Discovery features (for example, finding books similar to one in your tree)

## 3. Functional requirements

### Tree

| ID | Requirement |
|---|---|
| FR-1 | The home page shows the user's tree of books. |
| FR-2 | The user can add a book as a branch off an existing book. The new book becomes that book's child. |
| FR-3 | The user can add the first book of a tree, which has no parent (the root). |
| FR-4 | Each branch can record why the books are connected: a shared topic, genre, idea or vibe (the *relation type*). |

### Books

| ID | Requirement |
|---|---|
| FR-5 | Each book has a **title** (required). |
| FR-6 | Each book has **one image**, such as a cover or a picture the user chooses. The user uploads it. |
| FR-7 | Each book has a **memo** for the user's thoughts and feelings about it. |
| FR-8 | Each book has an optional **rating out of 5**. |
| FR-9 | The user can edit a book's title, image, memo and rating after creating it. |

## 4. Conceptual data

This section describes the data the app needs, not how it is stored.

**Book**

| Field | Required | Notes |
|---|---|---|
| Title | Yes | |
| Image | See open question 6 | One image per book |
| Memo | No | Free text |
| Rating | No | Out of 5 |
| Parent book | No | Empty for a root book |
| Relation type | No | Topic, genre, idea or vibe. Describes the link to the parent book. |

## 5. Visual design

| ID | Requirement |
|---|---|
| UI-1 | The tree is drawn with **curved, simple lines** so it reads as a tree. It is stylized, not realistic. |
| UI-2 | There are **no leaf graphics**. The books themselves (title and image) act as the leaves. |
| UI-3 | The app arranges the tree automatically. The user does not position books by hand. |
| UI-4 | The color scheme is simple for now. It can be refined later. |

## 6. Constraints

- Built and run by one developer, so the app must be easy to deploy and low-maintenance.
- Hosting cost should be as low as possible, free if feasible.
- The backend is written in Java.

## 7. Open questions

1. **One tree or several?** Can a user have more than one root book (a forest), or is there always a single tree?
2. **Deleting books:** Can a book be deleted? If so, what happens to its branches: are they deleted too, or moved up to its parent?
3. **Moving branches:** Can a book be moved to a different parent after it is added?
4. **Relation type:** Is it required for every branch? Is the list fixed (topic, genre, idea, vibe), or can the user write their own?
5. **Rating:** Whole stars only, or half stars?
6. **Image:** Is it required, or can a book have no image (with a placeholder shown)? Should the app ever fetch cover images automatically?
7. **Tree view:** Does the tree grow upward from the bottom like a real tree, downward, or sideways? Can the user pan and zoom?
8. **Book details:** Where do the memo and rating appear: in a side panel, a pop-up, or a separate page?
9. **Reading info:** Should a book record anything else, such as author, date read or reading status?
10. **Before authentication exists:** Is the MVP a single shared tree (one user), or should the data already be structured per user?
