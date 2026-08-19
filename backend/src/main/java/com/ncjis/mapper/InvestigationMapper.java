package com.ncjis.mapper;

import com.ncjis.dto.investigation.InvestigationDtos.EvidenceDTO;
import com.ncjis.dto.investigation.InvestigationDtos.InterrogationDTO;
import com.ncjis.dto.investigation.InvestigationDtos.InvestigationDTO;
import com.ncjis.dto.investigation.InvestigationDtos.ParticipantDTO;
import com.ncjis.dto.investigation.InvestigationDtos.PersonDTO;
import com.ncjis.entity.Evidence;
import com.ncjis.entity.Interrogation;
import com.ncjis.entity.Investigation;
import com.ncjis.entity.InvestigationParticipant;
import com.ncjis.entity.Suspect;
import com.ncjis.entity.Victim;
import com.ncjis.entity.Witness;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.UUID;

@Mapper(componentModel = "spring", imports = MapperSupport.class)
public interface InvestigationMapper {

    /**
     * @param caseId id of the judicial case this investigation was transferred to,
     *               or {@code null} while it is still with the police
     */
    @Mapping(target = "reportId", source = "investigation.report.id")
    @Mapping(target = "reportReference", source = "investigation.report.reference")
    @Mapping(target = "leadInvestigatorId", source = "investigation.leadInvestigator.id")
    @Mapping(target = "leadInvestigatorName",
            expression = "java(MapperSupport.nameOf(investigation.getLeadInvestigator()))")
    @Mapping(target = "openedById", source = "investigation.openedBy.id")
    @Mapping(target = "caseId", source = "caseId")
    @Mapping(target = "participantCount",
            expression = "java(MapperSupport.sizeOf(investigation.getParticipants()))")
    @Mapping(target = "suspectCount", expression = "java(MapperSupport.sizeOf(investigation.getSuspects()))")
    @Mapping(target = "evidenceCount", expression = "java(MapperSupport.sizeOf(investigation.getEvidence()))")
    InvestigationDTO toDto(Investigation investigation, UUID caseId);

    default InvestigationDTO toDto(Investigation investigation) {
        return toDto(investigation, null);
    }

    @Mapping(target = "investigationId", source = "investigation.id")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "userName", expression = "java(MapperSupport.nameOf(participant.getUser()))")
    @Mapping(target = "userEmail", expression = "java(MapperSupport.emailOf(participant.getUser()))")
    ParticipantDTO toDto(InvestigationParticipant participant);

    @Mapping(target = "investigationId", source = "investigation.id")
    @Mapping(target = "contact", ignore = true)
    @Mapping(target = "statement", ignore = true)
    @Mapping(target = "notes", ignore = true)
    PersonDTO toDto(Suspect suspect);

    @Mapping(target = "investigationId", source = "investigation.id")
    @Mapping(target = "nationalId", ignore = true)
    @Mapping(target = "description", ignore = true)
    @Mapping(target = "statement", ignore = true)
    @Mapping(target = "inCustody", ignore = true)
    PersonDTO toDto(Victim victim);

    @Mapping(target = "investigationId", source = "investigation.id")
    @Mapping(target = "nationalId", ignore = true)
    @Mapping(target = "description", ignore = true)
    @Mapping(target = "notes", ignore = true)
    @Mapping(target = "inCustody", ignore = true)
    PersonDTO toDto(Witness witness);

    @Mapping(target = "investigationId", source = "investigation.id")
    @Mapping(target = "collectedById", source = "collectedBy.id")
    @Mapping(target = "collectedByName", expression = "java(MapperSupport.nameOf(evidence.getCollectedBy()))")
    EvidenceDTO toDto(Evidence evidence);

    @Mapping(target = "investigationId", source = "investigation.id")
    @Mapping(target = "suspectId", source = "suspect.id")
    @Mapping(target = "suspectName",
            expression = "java(interrogation.getSuspect() == null ? null "
                    + ": interrogation.getSuspect().getFirstName() + \" \" + interrogation.getSuspect().getLastName())")
    @Mapping(target = "interviewerId", source = "interviewer.id")
    @Mapping(target = "interviewerName", expression = "java(MapperSupport.nameOf(interrogation.getInterviewer()))")
    InterrogationDTO toDto(Interrogation interrogation);
}
