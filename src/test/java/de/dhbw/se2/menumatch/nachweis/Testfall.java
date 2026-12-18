package de.dhbw.se2.menumatch.nachweis;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Links a JUnit test to a test scenario of chapter 11.5 (T01-T16). */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Testfall {

    /** Scenario id, e.g. "T01". */
    String id();

    /** System case, e.g. "SF01". */
    String ablauf();

    /** Input as described in chapter 11.5. */
    String eingabe();

    /** Expected result as described in chapter 11.5. */
    String erwartet();
}
