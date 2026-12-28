package com.booktree.book;

/** What happens to the books below a deleted book. */
public enum DeleteMode {

	/** One child takes the deleted book's place, and the other children move under that child. */
	KEEP_BRANCH,

	/** Every book below the deleted book is deleted too. */
	DELETE_BRANCH

}
