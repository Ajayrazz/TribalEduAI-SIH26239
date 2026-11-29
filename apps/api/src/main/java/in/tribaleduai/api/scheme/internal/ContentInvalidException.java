package in.tribaleduai.api.scheme.internal;

import in.tribaleduai.api.shared.web.ApiError;
import in.tribaleduai.api.shared.web.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;

/** Scheme content failed validation; each issue is reported as a field error with its JSON path. */
class ContentInvalidException extends ApiException {

    private final List<ApiError.FieldError> errors;

    ContentInvalidException(List<SchemeContentValidator.Issue> issues) {
        super(HttpStatus.BAD_REQUEST, "SCHEME_CONTENT_INVALID", "The scheme configuration has problems. See the listed fields.");
        this.errors = issues.stream().map(i -> new ApiError.FieldError(i.path(), "INVALID", i.message())).toList();
    }

    @Override
    public List<ApiError.FieldError> fieldErrors() {
        return errors;
    }
}
