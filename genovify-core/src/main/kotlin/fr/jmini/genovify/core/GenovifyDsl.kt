package fr.jmini.genovify.core

/**
 * Marks the creators of the DSLs: inside a nested block, the functions of the outer blocks can not be called by accident.
 */
@DslMarker
public annotation class GenovifyDsl
