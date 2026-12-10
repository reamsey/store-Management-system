package com.storesaas.accesscontrol.staff.application;

import com.storesaas.accesscontrol.staff.api.StaffDtos.StaffMemberDto;
import com.storesaas.accesscontrol.staff.domain.StaffMember;
import org.mapstruct.Mapper;

@Mapper
public interface StaffMapper {

    StaffMemberDto toDto(StaffMember entity);
}
