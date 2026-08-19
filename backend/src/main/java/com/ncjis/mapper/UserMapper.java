package com.ncjis.mapper;

import com.ncjis.dto.user.UserDTO;
import com.ncjis.entity.Role;
import com.ncjis.entity.User;
import com.ncjis.entity.enums.RoleCode;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.LinkedHashSet;
import java.util.Set;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "fullName", expression = "java(user.fullName())")
    @Mapping(target = "roles", expression = "java(roleCodes(user))")
    UserDTO toDto(User user);

    default Set<RoleCode> roleCodes(User user) {
        if (user.getRoles() == null) {
            return Set.of();
        }
        // LinkedHashSet keeps the catalogue order, so payloads are stable between calls.
        Set<RoleCode> codes = new LinkedHashSet<>();
        user.getRoles().stream()
                .map(Role::getCode)
                .sorted()
                .forEach(codes::add);
        return codes;
    }
}
