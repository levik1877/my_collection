package ru.MyCollection.App.exception;

public final class ValidationErrorMessage {
    private ValidationErrorMessage() {}

    public static final String NOT_BLANK = "The field must contain at least one non-whitespace character";
    public static final String NOT_NULL = "The field is required";
    public static final String INVALID_EMAIL = "Enter a valid email address";
    public static final String SIZE_MAX = "The size must not exceed {max}";
    public static final String SIZE_MIN = "The size must be at least {min}";
    public static final String SIZE_RANGE = "The size must be between {min} and {max}";
    public static final String POSITIVE = "The value must be greater than 0";
    public static final String MIN_VALUE = "The value must be greater than or equal to {value}";
    public static final String MAX_VALUE = "The value must be less than or equal to {value}";
    public static final String DECIMAL_MIN = "The value must be greater than or equal to {value}";
    public static final String DIGITS = "The number must have at most {integer} integer digits and {fraction} fractional digits";
    public static final String INVALID_FORMAT = "The field has an invalid format";
}
