const MAX_STARS = 5

type StarRatingProps = {
  /** 0.5 to 5 in half-star steps. */
  rating: number
}

/** Shows a rating as five stars, filled to the rating (half stars included). */
export function StarRating({ rating }: StarRatingProps) {
  const fillPercent = (rating / MAX_STARS) * 100

  return (
    <span className="star-rating" role="img" aria-label={`Rated ${rating} out of ${MAX_STARS}`}>
      <span className="star-rating__stars" aria-hidden="true">
        <span className="star-rating__empty">{'★'.repeat(MAX_STARS)}</span>
        <span className="star-rating__filled" style={{ width: `${fillPercent}%` }}>
          {'★'.repeat(MAX_STARS)}
        </span>
      </span>
      <span className="star-rating__value" aria-hidden="true">
        {rating}
      </span>
    </span>
  )
}
