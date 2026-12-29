package dev.sivalabs.jam.publishing;

/** An action on an edition was refused. The message is shown to the admin. */
class EditionActionException extends RuntimeException {
    EditionActionException(String message) {
        super(message);
    }
}
