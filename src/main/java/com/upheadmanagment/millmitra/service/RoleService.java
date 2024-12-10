package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.RoleDTO;
import com.upheadmanagment.millmitra.entity.Role;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.repository.RoleRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RoleService {

    @Autowired
    private RoleRepo roleRepo;

    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;

//Create Role----------------------
    public RoleDTO createRole(RoleDTO roleDTO) throws InvalidArgumentException, AppException, MissingHeaderException {
        Role role=modelMapper.map(roleDTO,Role.class);
        try{
           role.setRoleName(Roles.valueOf(roleDTO.getRoleName().toUpperCase()));
        }catch (Exception e){
            throw  new InvalidArgumentException(massagesUtil.languageProcess("RoleService.global.InvalidArgumentException.message",new Object[]{roleDTO.getRoleName()}));
        }
        if (roleRepo.roleExist(role.getRoleName())){
            throw new InvalidArgumentException(massagesUtil.languageProcess("RoleService.createRole.InvalidArgumentException.exist.message",new Object[]{roleDTO.getRoleName()}));
        }

        try{
            Role saveRole=roleRepo.save(role);
            return modelMapper.map(saveRole,RoleDTO.class);
        }catch (Exception e){
            throw new AppException(massagesUtil.languageProcess("RoleService.createRole.AppException.message",null));
        }
    }

//    Get All Roles--------------------------------
//    public List<RoleDTO> getRoles(){
//        List<Role>roles=roleRepo.findAll();
//        return  roles.stream().map(role -> modelMapper.map(role,RoleDTO.class)).collect(Collectors.toList());
//
//    }

    public Map<String, Object> getRoles(int page, int size) {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<Role> rolesPage = roleRepo.findAll(pageable);

        // Convert each Role entity to RoleDTO
        List<RoleDTO> roleDTOs = rolesPage.getContent().stream()
                .map(role -> modelMapper.map(role, RoleDTO.class))
                .collect(Collectors.toList());

        // Return response as a Map
        return Map.of(
                "Content", roleDTOs,
                "currentPage", rolesPage.getNumber() + 1,
                "totalItems", rolesPage.getTotalElements(),
                "totalPages", rolesPage.getTotalPages()
        );
    }

//    Update Role -----------------------
    public RoleDTO updateRole(RoleDTO roleDTO) throws InvalidArgumentException, MissingHeaderException {
        Roles rolesName;
        try{
            rolesName = Roles.valueOf(roleDTO.getRoleName().toUpperCase());
        }catch (IllegalArgumentException e){
            throw new InvalidArgumentException(massagesUtil.languageProcess("RoleService.global.InvalidArgumentException.message",new Object[]{roleDTO.getRoleName()}));
        }
        Role odlRole=roleRepo.findById(roleDTO.getId()).orElseThrow(()-> {
            try {
                return new InvalidArgumentException(massagesUtil.languageProcess("RoleService.updateRole.InvalidArgumentException.message",new Object[]{roleDTO.getId()}));
            } catch (InvalidArgumentException | MissingHeaderException e) {
                throw new RuntimeException(e);
            }
        });
        odlRole.setRoleName(rolesName);
        Role updatedRole=roleRepo.save(odlRole);
        return  modelMapper.map(updatedRole,RoleDTO.class);
    }


}
