package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.RoleDTO;
import com.upheadmanagment.millmitra.entity.Role;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.RoleRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RoleService {

    @Autowired
    private RoleRepo roleRepo;

    @Autowired
    private ModelMapper modelMapper;

//Create Role----------------------
    public RoleDTO createRole(RoleDTO roleDTO) throws InvalidArgumentException, AppException {
        Role role=modelMapper.map(roleDTO,Role.class);
        try{
           role.setRoleName(Roles.valueOf(roleDTO.getRoleName().toUpperCase()));
        }catch (Exception e){
            throw  new InvalidArgumentException("Invalid role name: "+roleDTO.getRoleName());
        }
        if (roleRepo.roleExist(role.getRoleName())){
            throw new InvalidArgumentException("Role with name"+role.getRoleName()+"already exist");
        }

        try{
            Role saveRole=roleRepo.save(role);
            return modelMapper.map(saveRole,RoleDTO.class);
        }catch (Exception e){
            throw new AppException("Error while creating Role");
        }
    }

//    Get All Roles--------------------------------
    public List<RoleDTO> getRoles(){
        List<Role>roles=roleRepo.findAll();
        return  roles.stream().map(role -> modelMapper.map(role,RoleDTO.class)).collect(Collectors.toList());

    }

//    Update Role -----------------------
    public RoleDTO updateRole(RoleDTO roleDTO)throws  InvalidArgumentException{
        Roles rolesenum;
        try{
            rolesenum = Roles.valueOf(roleDTO.getRoleName().toUpperCase());
        }catch (IllegalArgumentException e){
            throw new InvalidArgumentException("Invalid role name"+roleDTO.getRoleName());
        }
        Role odlRole=roleRepo.findById(roleDTO.getId()).orElseThrow(()->new InvalidArgumentException("Role not found for ID"+roleDTO.getId()));
        odlRole.setRoleName(rolesenum);
        Role updatedRole=roleRepo.save(odlRole);
        return  modelMapper.map(updatedRole,RoleDTO.class);
    }


}
