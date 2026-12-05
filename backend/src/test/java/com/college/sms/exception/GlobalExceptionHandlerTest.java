package com.college.sms.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void identifiesProfilePhotoColumnSizeFailure() {
        var exception = new DataIntegrityViolationException(
                "Could not execute statement",
                new SQLException("Data too long for column 'image_data'", "22001", 1406));

        var response = handler.integrity(exception);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("Profile photo storage needs a database update. Apply the profile-photo migration and retry.",
                response.getBody().get("message"));
    }

    @Test
    void keepsOtherIntegrityFailuresAsConflicts() {
        var exception = new DataIntegrityViolationException(
                "Could not execute statement",
                new SQLException("Duplicate entry", "23000", 1062));

        var response = handler.integrity(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }
}
