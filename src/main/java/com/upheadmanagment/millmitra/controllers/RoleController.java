package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.RoleDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.service.RoleService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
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
    @Autowired
    private MassagesUtil massagesUtil;


    @PostMapping("/create-role")
    public ResponseEntity<Object> createRole(@RequestBody RoleDTO roleDTO) throws InvalidArgumentException, AppException, MissingRequestHeaderException, MissingHeaderException {
        RoleDTO createdRole = roleService.createRole(roleDTO);
        GlobalResponse<Object> response =new GlobalResponse<>();
        response.setData(createdRole);
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return  ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/get-roles")
    public ResponseEntity<GlobalResponse<Map<String, Object>>> getRoles(@RequestParam(defaultValue = "0",required = false) int page,
                                                                       @RequestParam(defaultValue = "10",required = false) int size) throws InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        Map<String, Object> rolesResponse = roleService.getRoles(page, size);
        GlobalResponse<Map<String, Object>> response=new GlobalResponse<>();
        response.setData(rolesResponse);
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setStatus(HttpStatus.OK.value());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update-role")
    public ResponseEntity<Object> UpdateRole(@RequestBody RoleDTO roleDTO) throws InvalidArgumentException, MissingRequestHeaderException, MissingHeaderException {
        RoleDTO updatedRole=roleService.updateRole(roleDTO);
        GlobalResponse<RoleDTO> response=new GlobalResponse<>();
        response.setData(updatedRole);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return  ResponseEntity.ok(response);

    }
}
