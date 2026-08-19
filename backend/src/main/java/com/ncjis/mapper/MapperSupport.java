package com.ncjis.mapper;

import com.ncjis.entity.User;

/**
 * Null-safe helpers shared by the MapStruct mappers.
 *
 * <p>Most associations in the domain are optional ({@code reviewedBy}, {@code judge},
 * {@code leadInvestigator}, ...), so every derived display field has to tolerate a
 * missing target. Keeping these in one place stops each mapper from re-inventing
 * the same null check inside a generated expression.
 */
public final class MapperSupport {

    private MapperSupport() {
    }

    public static String nameOf(User user) {
        return user == null ? null : user.fullName();
    }

    public static String emailOf(User user) {
        return user == null ? null : user.getEmail();
    }

    public static int sizeOf(java.util.Collection<?> collection) {
        return collection == null ? 0 : collection.size();
    }
}
