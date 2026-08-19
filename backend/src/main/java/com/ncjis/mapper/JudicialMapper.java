package com.ncjis.mapper;

import com.ncjis.dto.judicial.JudicialDtos.CourtDecisionDTO;
import com.ncjis.dto.judicial.JudicialDtos.CourtHearingDTO;
import com.ncjis.dto.judicial.JudicialDtos.JudicialCaseDTO;
import com.ncjis.entity.CourtDecision;
import com.ncjis.entity.CourtHearing;
import com.ncjis.entity.JudicialCase;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", imports = MapperSupport.class)
public interface JudicialMapper {

    @Mapping(target = "investigationId", source = "investigation.id")
    @Mapping(target = "investigationReference", source = "investigation.reference")
    @Mapping(target = "prosecutorId", source = "prosecutor.id")
    @Mapping(target = "prosecutorName", expression = "java(MapperSupport.nameOf(judicialCase.getProsecutor()))")
    @Mapping(target = "judgeId", source = "judge.id")
    @Mapping(target = "judgeName", expression = "java(MapperSupport.nameOf(judicialCase.getJudge()))")
    @Mapping(target = "decisionCount", expression = "java(MapperSupport.sizeOf(judicialCase.getDecisions()))")
    @Mapping(target = "hearingCount", expression = "java(MapperSupport.sizeOf(judicialCase.getHearings()))")
    JudicialCaseDTO toDto(JudicialCase judicialCase);

    @Mapping(target = "caseId", source = "judicialCase.id")
    @Mapping(target = "judgeId", source = "judge.id")
    @Mapping(target = "judgeName", expression = "java(MapperSupport.nameOf(decision.getJudge()))")
    CourtDecisionDTO toDto(CourtDecision decision);

    @Mapping(target = "caseId", source = "judicialCase.id")
    @Mapping(target = "judgeId", source = "judge.id")
    @Mapping(target = "judgeName", expression = "java(MapperSupport.nameOf(hearing.getJudge()))")
    CourtHearingDTO toDto(CourtHearing hearing);
}
