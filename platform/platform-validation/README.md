# platform-validation

Common Jakarta Bean Validation annotations and structured validation error mapping.

## Provided Components
- `@ValidCurrency` — validates supported currencies (`USD`, `KHR`).
- `@ValidPhone` — validates international/E.164 phone numbers.
- `@NotBlankIfPresent` — validates optional string fields (e.g., PATCH payloads).
- `ValidationErrorMapper` — converts `BindingResult` and `ConstraintViolation` sets into field error lists and RFC 9457 `ProblemDetail`.
