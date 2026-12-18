package de.dhbw.se2.menumatch.weg;

/** Technical error: the routing server cannot be reached (not a functional end state of SF02). */
public class KartendienstNichtErreichbarException extends RuntimeException {

    public KartendienstNichtErreichbarException(String nachricht, Throwable ursache) {
        super(nachricht, ursache);
    }
}
