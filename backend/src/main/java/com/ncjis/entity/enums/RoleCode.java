package com.ncjis.entity.enums;

/**
 * The fixed RBAC role catalogue. The ordinal-independent {@code id} mirrors the
 * primary key seeded by migration V002 so that the enum and the {@code roles}
 * table can never drift apart.
 *
 * <p>Spring Security authorities are built as {@code ROLE_ + name()}, which is what
 * {@code hasRole(...)} / {@code hasAnyRole(...)} expect in {@code @PreAuthorize}.
 */
public enum RoleCode {

    SUPER_ADMIN(1),
    CITIZEN(2),
    POLICE_OFFICER(3),
    INVESTIGATOR(4),
    JUDGE(5),
    PROSECUTOR(6),
    PRISON_ADMIN(7),
    PRISON_OFFICER(8);

    private final short id;

    RoleCode(int id) {
        this.id = (short) id;
    }

    public short getId() {
        return id;
    }

    public String authority() {
        return "ROLE_" + name();
    }
}
