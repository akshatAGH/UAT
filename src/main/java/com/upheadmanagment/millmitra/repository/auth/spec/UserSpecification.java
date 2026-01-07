/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.auth.spec;

import com.upheadmanagment.millmitra.entity.auth.Role;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.auth.UserRoles;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class UserSpecification {

    /**
     * Creates a specification to filter users with optional role filter.
     *
     * @param role Optional role to filter users by
     * @return Specification for filtering users
     */
    public static Specification<User> withFilters(Roles role) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Always filter out deleted users
            predicates.add(criteriaBuilder.equal(root.get("deleted"), false));

            // Filter by role if provided
            if (role != null) {
                // Create subquery to find user IDs with the specified role
                Subquery<Long> roleSubquery = query.subquery(Long.class);
                Root<UserRoles> userRolesRoot = roleSubquery.from(UserRoles.class);
                Root<Role> roleRoot = roleSubquery.from(Role.class);

                roleSubquery.select(userRolesRoot.get("userId"))
                        .where(
                                criteriaBuilder.and(
                                        criteriaBuilder.equal(userRolesRoot.get("roleId"), roleRoot.get("id")),
                                        criteriaBuilder.equal(roleRoot.get("roleName"), role),
                                        criteriaBuilder.equal(userRolesRoot.get("deleted"), false),
                                        criteriaBuilder.equal(roleRoot.get("deleted"), false)
                                )
                        );

                predicates.add(root.get("id").in(roleSubquery));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}

