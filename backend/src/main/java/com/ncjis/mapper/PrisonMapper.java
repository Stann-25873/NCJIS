package com.ncjis.mapper;

import com.ncjis.dto.prison.PrisonDtos.PrisonerDTO;
import com.ncjis.dto.prison.PrisonDtos.PrisonerMovementDTO;
import com.ncjis.entity.Prisoner;
import com.ncjis.entity.PrisonerMovement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", imports = MapperSupport.class)
public interface PrisonMapper {

    @Mapping(target = "caseId", source = "judicialCase.id")
    @Mapping(target = "caseReference", source = "judicialCase.reference")
    @Mapping(target = "movementCount", expression = "java(MapperSupport.sizeOf(prisoner.getMovements()))")
    PrisonerDTO toDto(Prisoner prisoner);

    @Mapping(target = "prisonerId", source = "prisoner.id")
    @Mapping(target = "recordedById", source = "recordedBy.id")
    @Mapping(target = "recordedByName", expression = "java(MapperSupport.nameOf(movement.getRecordedBy()))")
    PrisonerMovementDTO toDto(PrisonerMovement movement);
}
