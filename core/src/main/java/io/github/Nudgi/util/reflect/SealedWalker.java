package io.github.Nudgi.util.reflect;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class SealedWalker {
    private SealedWalker() {}

    @SuppressWarnings("unchecked")
    private static <T> List<Class<? extends T>> permittedSubclassesOf(Class<T> clazz) {
        return List.of((Class<? extends T>[])clazz.getPermittedSubclasses());
    }

     /// Walks a possibly-{@code sealed} hierarchy, returning all Class tokens representing
     /// subtypes of type {@code T} and that are *discoverable.*
     /// 
     /// A type D is *discoverable* if and only if:
     /// 
     /// - D is {@code T}, or
     /// - There exists a *discoverable* {@code sealed} type A where
     /// A {@code permits} D.
     /// 
     /// @param <T> the type to traverse.
     /// @param clazz the Class token representing type {@code T}.
     /// @return a mutable Set containing Class tokens representing
     /// <i>discoverable</i> subtypes of {@code T}.
     /// @throws NullPointerException if {@code clazz == null}
     /// @apiNote If the type {@code T} is not {@code sealed}, the Set returned by
     /// this method always contains one element: {@code clazz} itself.
    public static <T> Set<Class<? extends T>> walkHierarchy(Class<T> clazz) {
        Set<Class<? extends T>> results = new HashSet<>();
        results.add(clazz);

        if (clazz.isSealed()) {
            results.addAll(permittedSubclassesOf(clazz).stream()
                .<Set<? extends Class<? extends T>>>map(SealedWalker::walkHierarchy)
                .flatMap(Set::stream)
                .collect(Collectors.toSet())
            );
        }
        return results;
    }
}
