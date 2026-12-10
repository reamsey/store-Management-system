package com.storesaas.subscription.plan.application;

import com.storesaas.subscription.plan.api.PlanDtos.PlanDto;
import com.storesaas.subscription.plan.api.PlanDtos.PlanFeatureDto;
import com.storesaas.subscription.plan.domain.Plan;
import com.storesaas.subscription.plan.domain.PlanFeature;
import org.mapstruct.Mapper;

@Mapper
public interface PlanMapper {

    PlanDto toDto(Plan entity);

    PlanFeatureDto toFeatureDto(PlanFeature entity);
}
