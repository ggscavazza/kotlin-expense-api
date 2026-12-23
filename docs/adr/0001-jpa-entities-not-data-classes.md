# JPA Entities Are Regular Classes, Not Kotlin Data Classes

**Status**: accepted

We decided to declare JPA `@Entity` classes as regular Kotlin classes (opened via `kotlin-jpa` and `kotlin-spring` compiler plugins) instead of `data class`. Using `data class` on JPA entities breaks Hibernate lazy proxies, generates `equals`/`hashCode` over mutable fields, and risks `LazyInitializationException` in `toString`, whereas domain models and DTOs remain immutable `data class` types with `@JvmInline value class` IDs.
