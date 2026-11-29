package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.shared.web.ApiError;
import in.tribaleduai.api.shared.web.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;

/** A validation failure tied to specific fields (rendered as VALIDATION_ERROR with fieldErrors). */
class FieldValidationException extends ApiException {

    private final List<ApiError.FieldError> fieldErrors;

    FieldValidationException(List<ApiError.FieldError> fieldErrors) {
        super(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Please correct the highlighted fields.");
        this.fieldErrors = fieldErrors;
    }

    @Override
    public List<ApiError.FieldError> fieldErrors() {
        return fieldErrors;
    }
}
