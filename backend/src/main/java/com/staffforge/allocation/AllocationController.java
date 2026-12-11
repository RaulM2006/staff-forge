package com.staffforge.allocation;

import com.staffforge.allocation.dto.AllocationOverviewDto;
import com.staffforge.allocation.dto.AllocationResponseDto;
import com.staffforge.allocation.dto.CreateAllocationRequestDto;
import com.staffforge.allocation.dto.MyAllocationResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/allocations")
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PROJECT_MANAGER', 'RESOURCE_MANAGER')")
    public ResponseEntity<AllocationResponseDto> createAllocation(
            @Valid @RequestBody CreateAllocationRequestDto request
    ) {
        AllocationResponseDto response = allocationService.createAllocation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'RESOURCE_MANAGER')")
    public ResponseEntity<List<AllocationOverviewDto>> getAllAllocations() {
        return ResponseEntity.ok(allocationService.getAllAllocations());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'RESOURCE_MANAGER')")
    public ResponseEntity<Void> deleteAllocation(@PathVariable Long id) {
        allocationService.deleteAllocation(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<List<MyAllocationResponseDto>> getMyAllocations(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        List<MyAllocationResponseDto> allocations = allocationService.getMyAllocations(userDetails.getUsername());
        return ResponseEntity.ok(allocations);
    }
}