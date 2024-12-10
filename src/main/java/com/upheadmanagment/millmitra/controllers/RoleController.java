package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.RoleDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.RoleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/role")
@Tag(name = "Role APIs")
public class RoleController {

    @Autowired
    RoleService roleService;


    @PostMapping("/create-role")
    public ResponseEntity<Object> createRole(@RequestBody RoleDTO roleDTO) throws InvalidArgumentException, AppException {
        RoleDTO createdRole = roleService.createRole(roleDTO);
        GlobalResponse<Object> response =new GlobalResponse<>();
        response.setData(createdRole);
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage("Role Created Successfully");
        return  ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

//    @GetMapping("/get-roles")
//    public ResponseEntity<GlobalResponse<List<RoleDTO>>> getRoles(){
//        List<RoleDTO> roles = roleService.getRoles();
//        GlobalResponse<List<RoleDTO>> response=new GlobalResponse<>();
//        response.setData(roles);
//        response.setMessage("Role Fetch Successfully");
//        response.setStatus(HttpStatus.OK.value());
//        return ResponseEntity.ok(response);
//    }

    @GetMapping("/get-roles")
    public ResponseEntity<GlobalResponse<Map<String, Object>>> getRoles(@RequestParam(defaultValue = "0",required = false) int page,
                                                                        @RequestParam(defaultValue = "10",required = false) int size){
        Map<String, Object> rolesResponse = roleService.getRoles(page, size);
        GlobalResponse<Map<String, Object>> response = new GlobalResponse<>();
        response.setData(rolesResponse);
        response.setMessage("Role Fetch Successfully");
        response.setStatus(HttpStatus.OK.value());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update-role")
    public ResponseEntity<GlobalResponse<RoleDTO>> UpdateRole(@RequestBody RoleDTO roleDTO)throws InvalidArgumentException{
        RoleDTO updatedRole=roleService.updateRole(roleDTO);
        GlobalResponse<RoleDTO> response=new GlobalResponse<>();
        response.setData(updatedRole);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Role Updated Successfully");
        return  ResponseEntity.ok(response);

    }
}
