package fr.jmini.genovify.java

/**
 * The modifiers of a type, a field, a method or a constructor: `PUBLIC + STATIC`. They are written in the usual order.
 *
 * If a modifier is allowed for this declaration, or with the others, is checked by the Java compiler only.
 */
public class Modifiers private constructor(
    private val keywords: Set<String>,
) {
    internal constructor(vararg keywords: String) : this(keywords.toSet())

    public operator fun plus(other: Modifiers): Modifiers = Modifiers(keywords + other.keywords)

    /** Whether all the [other] modifiers are present. */
    public operator fun contains(other: Modifiers): Boolean = keywords.containsAll(other.keywords)

    override fun toString(): String = ORDER.filter { it in keywords }.joinToString(" ")

    override fun equals(other: Any?): Boolean = other is Modifiers && other.keywords == keywords

    override fun hashCode(): Int = keywords.hashCode()

    private companion object {
        val ORDER =
            listOf(
                "public",
                "protected",
                "private",
                "abstract",
                "default",
                "static",
                "sealed",
                "non-sealed",
                "final",
                "transient",
                "volatile",
                "synchronized",
                "native",
                "strictfp",
            )
    }
}

/** No modifier: visible in the package. */
public val PACKAGE_PRIVATE: Modifiers = Modifiers()
public val PUBLIC: Modifiers = Modifiers("public")
public val PROTECTED: Modifiers = Modifiers("protected")
public val PRIVATE: Modifiers = Modifiers("private")
public val ABSTRACT: Modifiers = Modifiers("abstract")

/** For a method of an interface with a body. */
public val DEFAULT: Modifiers = Modifiers("default")
public val STATIC: Modifiers = Modifiers("static")
public val SEALED: Modifiers = Modifiers("sealed")
public val NON_SEALED: Modifiers = Modifiers("non-sealed")
public val FINAL: Modifiers = Modifiers("final")
public val TRANSIENT: Modifiers = Modifiers("transient")
public val VOLATILE: Modifiers = Modifiers("volatile")
public val SYNCHRONIZED: Modifiers = Modifiers("synchronized")
public val NATIVE: Modifiers = Modifiers("native")
public val STRICTFP: Modifiers = Modifiers("strictfp")

/** Where the absence of modifier does not mean the visibility in the package: in an interface or a block, for the constructor of an enum. */
internal val NO_MODIFIER = Modifiers()
