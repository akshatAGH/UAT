package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.RoleDTO;
import com.upheadmanagment.millmitra.entity.Role;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.RoleRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class RoleService {

    @Autowired
    private RoleRepo roleRepo;

    public Role createRole(RoleDTO roleDTO) throws InvalidArgumentException{
        try{
            Roles roleEnum=Roles.valueOf(roleDTO.getRoleName().toUpperCase());
            Role role=Role.builder().roleName(roleEnum).build();
            return roleRepo.save(role);
        }catch (IllegalArgumentException e){
            throw  new InvalidArgumentException("Invalid role name: "+roleDTO.getRoleName());
        }
    }


}
