package com.storesaas.accesscontrol.staff.api;

import com.storesaas.accesscontrol.common.application.PaginationSupport;
import com.storesaas.accesscontrol.staff.api.StaffDtos.StaffMemberDto;
import com.storesaas.accesscontrol.staff.application.StaffMapper;
import com.storesaas.accesscontrol.staff.domain.StaffMember;
import com.storesaas.accesscontrol.staff.domain.StaffMemberRepository;
import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@Validated
@RestController
@RequestMapping("/v1/access-control/staff")
public class StaffController {

    private final StaffMemberRepository staffMemberRepository;
    private final StaffMapper staffMapper;

    public StaffController(StaffMemberRepository staffMemberRepository, StaffMapper staffMapper) {
        this.staffMemberRepository = staffMemberRepository;
        this.staffMapper = staffMapper;
    }

    @GetMapping
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public ApiResponse<PageResponse<StaffMemberDto>> list(
            @RequestParam(required = false) String status,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        boolean hasQuery = query != null && !query.isBlank();
        String pattern = hasQuery ? "%" + query.trim().toLowerCase(Locale.ROOT) + "%" : "";
        String normalizedStatus = (status == null || status.isBlank()) ? null : status.trim();
        Page<StaffMember> result = staffMemberRepository.search(
                normalizedStatus,
                hasQuery,
                pattern,
                PaginationSupport.toPageable(new PageRequestParams(page, size, sortBy, direction)));
        return ApiResponse.ok(PaginationSupport.toPageResponse(result, staffMapper::toDto));
    }
}
