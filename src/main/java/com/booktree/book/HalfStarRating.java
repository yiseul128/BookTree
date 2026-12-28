package com.booktree.book;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** The rating must be 0.5 to 5 in steps of 0.5. {@code null} is valid and means not rated. */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = HalfStarRating.Validator.class)
@interface HalfStarRating {

	String message() default "Rating must be between 0.5 and 5 in steps of 0.5";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

	class Validator implements ConstraintValidator<HalfStarRating, Double> {

		@Override
		public boolean isValid(Double rating, ConstraintValidatorContext context) {
			return rating == null || Book.isValidRating(rating);
		}

	}

}
