package com.upheadmanagment.millmitra.controller;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.RoleDTO;
import com.upheadmanagment.millmitra.entity.Role;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.RoleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/role")
public class RoleController {

    @Autowired
    RoleService roleService;


    @PostMapping("/create-role")
    public ResponseEntity<Object> createRole(@RequestBody RoleDTO roleDTO) throws InvalidArgumentException{
        Role createdRole = roleService.createRole(roleDTO);
        GlobalResponse<Object> response =new GlobalResponse<>();
        response.setData(createdRole);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Role Created Successfully");
        return  ResponseEntity.ok(response);
    }

    @GetMapping("/get-roles")
    public ResponseEntity<GlobalResponse<List<Role>>> getRoles(){
        List<Role> roles = roleService.getRoles();
        GlobalResponse<List<Role>> response=new GlobalResponse<>();
        response.setData(roles);
        response.setMessage("Role Fetch Successfully");
        response.setStatus(HttpStatus.OK.value());
        return ResponseEntity.ok(response);
    }

    @PutMapping("update-role/{id}")
    public ResponseEntity<Object> UpdateRole(@RequestBody RoleDTO roleDTO, @PathVariable Long id)throws InvalidArgumentException{
        Role updatedRole=roleService.updateRole(roleDTO, id);
        GlobalResponse<Object> response=new GlobalResponse<>();
        response.setData(updatedRole);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Role Updated Successfully");
        return  ResponseEntity.ok(response);

    }
}
