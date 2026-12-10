package com.storesaas.referencedata.status.application;

import com.storesaas.referencedata.status.api.StatusDtos.StatusResponse;
import com.storesaas.referencedata.status.domain.Status;
import org.mapstruct.Mapper;

@Mapper
public interface StatusMapper {

    StatusResponse toResponse(Status entity);
}
