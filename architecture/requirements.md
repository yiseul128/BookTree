# BookTree: Requirements

**Status:** Draft. Requirements and design are being clarified.
**Last updated:** 2026-12-10

## 1. Concept

BookTree is a web app that records a person's reading history as a **tree**, not a linear to-read list. Each book can branch into other books the reader feels are connected to it, for example by topic, genre, idea or vibe. The app does not record the reason for a connection. The user builds a visual tree of their reading journey over time.

### Users and privacy

- Every user has **exactly one tree**.
- Trees are **private by default**. A user cannot see anyone else's tree.
- The core purpose is personal: each person builds their own reading tree.

## 2. MVP scope

### In scope

- A home page that shows the user's reading tree
- Adding, viewing, editing and deleting books in the tree
- Adding a book as a branch off an existing book
- Moving a book (with its branch) to a different parent
- A simple visual style and color scheme
- Sign-in with Google, with each user's tree private to them. Required before the first deployment (see section 3, Accounts).

### Development order

1. **Local development:** core tree and book features are built and run locally with a **placeholder user**. No sign-in yet.
2. **Before deployment:** Google sign-in replaces the placeholder. The MVP is not deployed without it.

### Deferred (not in MVP)

- Sharing trees between users (opt-in; trees stay private by default)
- Sign-in methods other than Google
- Discovery features (for example, finding books similar to one in your tree)
- Fetching cover images automatically. Users upload images themselves.

### Not planned

- Relation types (recording *why* two books are connected)

## 3. Functional requirements

### Tree

| ID | Requirement |
|---|---|
| FR-1 | The home page shows the user's tree of books. A user with no books sees a prompt to add their first book. |
| FR-2 | The user can add a book as a branch off an existing book. The new book becomes that book's child. |
| FR-3 | The user's first book becomes the **root** of the tree. A tree has exactly one root. |

### Books

| ID | Requirement |
|---|---|
| FR-5 | Each book has a **title** and an **author** (both required). |
| FR-6 | Each book has an optional **cover image**, which the user uploads. |
| FR-7 | Each book has an optional **memo** for the user's thoughts and feelings about it. |
| FR-8 | Each book has an optional **rating** from 0.5 to 5 stars, in half-star steps. |
| FR-9 | The user can edit a book's title, author, cover image, memo and rating after creating it, including removing the cover image. |

### Deleting a book

| ID | Requirement |
|---|---|
| FR-16 | The user can delete any book, including the root. Deleting asks for confirmation. |
| FR-17 | **No children:** the book is removed. |
| FR-18 | **Has children:** the user chooses one of two options: **keep the branch** (FR-19) or **delete the whole branch** (FR-25). |
| FR-19 | **Keep the branch:** with one child, that child takes the deleted book's place automatically. With several children, the user picks one to take its place, and the other children become children of the chosen book. |
| FR-25 | **Delete the whole branch:** the book and every book below it are deleted. The confirmation states how many books will be deleted. |
| FR-20 | Deleting the root works the same way: with "keep the branch", the chosen child becomes the new root. Deleting the root's whole branch, or the only book, leaves an empty tree. |
| FR-21 | Deleting a book also deletes its cover image. |

### Moving a book

| ID | Requirement |
|---|---|
| FR-22 | The user can move a book, with all the books below it, to a different parent. |
| FR-23 | A book cannot be moved under itself or under one of its own descendants. |
| FR-24 | The root cannot be moved, because the tree always has exactly one root. |

### Accounts

| ID | Requirement |
|---|---|
| FR-10 | Users sign in with their Google account. There are no separate passwords. |
| FR-11 | An account is created automatically the first time a user signs in. |
| FR-12 | A user can only see and change their own books and images. Requests for another user's data are refused as if the data did not exist. |
| FR-13 | Users can sign out. |
| FR-14 | Users stay signed in across app restarts or redeployments, until they sign out or the session expires. |
| FR-15 | During local development, the app runs as a fixed placeholder user without sign-in. The deployed app must never run in this mode. |

## 4. Conceptual data

This section describes the data the app needs, not how it is stored.

**Book**

| Field | Required | Notes |
|---|---|---|
| Title | Yes | |
| Author | Yes | |
| Owner | Yes | The user the book belongs to. Present from the start, even before authentication exists, so per-user trees need no data migration later. |
| Cover image | No | One per book, uploaded by the user |
| Memo | No | Free text |
| Rating | No | 0.5 to 5, in half-star steps |
| Parent book | No | Empty only for the root. Each user has exactly one root. |

**User**

| Field | Required | Notes |
|---|---|---|
| Google account ID | Yes | Google's permanent ID for the account. Used to recognize the user, because an email address can change. |
| Name | Yes | From the Google account |
| Email | Yes | From the Google account |
| Profile picture | No | From the Google account |
| Created at | Yes | First sign-in time |

Images are private: only the book's owner can view them.

## 5. Visual design

| ID | Requirement |
|---|---|
| UI-1 | The tree is drawn with **curved, simple lines** so it reads as a tree. It is stylized, not realistic. |
| UI-2 | There are **no leaf graphics**. The books themselves (title and image) act as the leaves. |
| UI-3 | The app arranges the tree automatically. The user does not position books by hand. |
| UI-4 | The color scheme is simple for now. It can be refined later. |
| UI-5 | The tree **grows upward**: the root is at the bottom and branches grow up. |
| UI-6 | The user can **pan and zoom** the tree. |
| UI-7 | Each book on the tree shows its **cover image and title** together. A book without a cover image shows its **title only**, with no placeholder graphic. |
| UI-8 | The author, memo and rating are **not shown on the tree**. Clicking a book opens a **pop-up** (tentative) with all its details. |

## 6. Constraints

- Built and run by one developer, so the app must be easy to deploy and low-maintenance.
- Hosting cost should be as low as possible, free if feasible.
- The backend is written in Java.
- Google requires a privacy policy page and, to open sign-in to the public, a domain you control.

## 7. Open questions

None at the moment.
