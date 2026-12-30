package fr.jmini.genovify.java

import fr.jmini.genovify.core.GenovifyDsl
import fr.jmini.genovify.core.Scope

/** Where types are declared: a file, another type or a block. Each function returns the declared type, to use it in the generator. */
@GenovifyDsl
public sealed interface TypeContainer {
    /** Used by the functions of this interface only. */
    public val placement: TypePlacement

    /** @param modifiers by default `public` for a type of a file, `public static` for a member, nothing in an interface or a block */
    public fun class_(
        name: String,
        modifiers: Modifiers = defaultModifiers(static = true),
        content: ClassCreator.() -> Unit = {},
    ): JavaType = placement.add(name, content) { ClassCreator(it, modifiers) }

    public fun interface_(
        name: String,
        modifiers: Modifiers = defaultModifiers(),
        content: InterfaceCreator.() -> Unit = {},
    ): JavaType = placement.add(name, content) { InterfaceCreator(it, modifiers) }

    public fun enum_(
        name: String,
        modifiers: Modifiers = defaultModifiers(),
        content: EnumCreator.() -> Unit = {},
    ): JavaType = placement.add(name, content) { EnumCreator(it, modifiers) }

    public fun record_(
        name: String,
        modifiers: Modifiers = defaultModifiers(),
        content: RecordCreator.() -> Unit = {},
    ): JavaType = placement.add(name, content) { RecordCreator(it, modifiers) }

    /** Declares an annotation type, `@interface`. */
    public fun annotationType(
        name: String,
        modifiers: Modifiers = defaultModifiers(),
        content: AnnotationTypeCreator.() -> Unit = {},
    ): JavaType = placement.add(name, content) { AnnotationTypeCreator(it, modifiers) }

    private fun defaultModifiers(static: Boolean = false) =
        when (placement.kind) {
            TypePlacement.Kind.FILE -> PUBLIC
            TypePlacement.Kind.MEMBER_OF_CLASS -> if (static) PUBLIC + STATIC else PUBLIC
            TypePlacement.Kind.MEMBER_OF_INTERFACE, TypePlacement.Kind.LOCAL -> NO_MODIFIER
        }
}

/**
 * Where and how the types of a [TypeContainer] are added.
 *
 * @property prefix start of the identifier of the declared types
 * @property scope the variables which are visible around the declared types
 */
public class TypePlacement internal constructor(
    private val context: JavaContext,
    internal val kind: Kind,
    private val prefix: String,
    private val scope: Scope?,
    private val declare: (() -> TypeCreator) -> Unit,
) {
    internal enum class Kind { FILE, MEMBER_OF_CLASS, MEMBER_OF_INTERFACE, LOCAL }

    internal fun <C : TypeCreator> add(
        name: String,
        content: C.() -> Unit,
        create: (TypeIdentity) -> C,
    ): JavaType {
        val id = prefix + name
        val self = context.declareType(id, local = kind == Kind.LOCAL)
        declare { create(TypeIdentity(context, name, id, self, kind == Kind.LOCAL, scope)).apply(content) }
        return self
    }
}

internal class TypeIdentity(
    val context: JavaContext,
    val name: String,
    val id: String,
    val self: JavaType,
    val local: Boolean,
    val scope: Scope?,
) {
    fun members(
        kind: TypePlacement.Kind,
        add: (String) -> Unit,
    ) = TypePlacement(context, if (local) TypePlacement.Kind.LOCAL else kind, "$id.", scope) { add(it().render()) }
}
