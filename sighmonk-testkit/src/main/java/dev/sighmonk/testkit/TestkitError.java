package dev.sighmonk.testkit;

/** A client-side failure with the HTTP status the testkit should answer with. */
final class TestkitError extends RuntimeException {
    final int status;

    TestkitError(int status, String message) {
        super(message);
        this.status = status;
    }
}
