package com.ecommerce.identity.web;

import com.ecommerce.identity.application.IdentityAdminService;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.AdminUserResponse;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.CreateUserRequest;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.PermissionSummaryResponse;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.RoleSummaryResponse;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.UpdateUserRolesRequest;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.UpdateUserStatusRequest;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.UpsertPermissionOverrideRequest;
import com.ecommerce.identity.web.dto.IdentityAdminDtos.UserPermissionOverrideResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
public class IdentityAdminController {

    private final IdentityAdminService identityAdminService;

    public IdentityAdminController(IdentityAdminService identityAdminService) {
        this.identityAdminService = identityAdminService;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('user:read')")
    public List<AdminUserResponse> listUsers() {
        return identityAdminService.listUsers();
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('user:read')")
    public List<RoleSummaryResponse> listRoles() {
        return identityAdminService.listRoles();
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('user:read')")
    public List<PermissionSummaryResponse> listPermissions() {
        return identityAdminService.listPermissions();
    }

    @GetMapping("/users/{id}/overrides")
    @PreAuthorize("hasAuthority('user:read')")
    public List<UserPermissionOverrideResponse> listUserOverrides(@PathVariable("id") UUID id) {
        return identityAdminService.listUserOverrides(id);
    }

    @PutMapping("/users/{id}/overrides")
    @PreAuthorize("hasAuthority('role:manage')")
    public UserPermissionOverrideResponse upsertUserOverride(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpsertPermissionOverrideRequest request
    ) {
        return identityAdminService.upsertUserOverride(id, request);
    }

    @DeleteMapping("/users/{id}/overrides/{overrideId}")
    @PreAuthorize("hasAuthority('role:manage')")
    public ResponseEntity<Void> deleteUserOverride(
            @PathVariable("id") UUID id,
            @PathVariable("overrideId") UUID overrideId
    ) {
        identityAdminService.deleteUserOverride(id, overrideId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('user:manage')")
    public ResponseEntity<AdminUserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(identityAdminService.createUser(request));
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAuthority('user:manage')")
    public AdminUserResponse updateUserStatus(
            @PathVariable("id") UUID id,
            @RequestBody UpdateUserStatusRequest request
    ) {
        return identityAdminService.updateUserStatus(id, request.active());
    }

    @PutMapping("/users/{id}/roles")
    @PreAuthorize("hasAuthority('role:manage')")
    public AdminUserResponse updateUserRoles(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateUserRolesRequest request
    ) {
        return identityAdminService.updateUserRoles(id, request.roleCodes());
    }
}