package com.ncjis.mapper;

import com.ncjis.dto.report.ReportDtos.ReportDTO;
import com.ncjis.entity.Report;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.UUID;

@Mapper(componentModel = "spring", imports = MapperSupport.class)
public interface ReportMapper {

    /**
     * @param investigationId id of the investigation opened on this report, or
     *                        {@code null} when none exists yet. It is passed in
     *                        rather than navigated because {@code Report} has no
     *                        back-reference to its investigation.
     */
    @Mapping(target = "citizenId", source = "report.citizen.id")
    @Mapping(target = "citizenName", expression = "java(MapperSupport.nameOf(report.getCitizen()))")
    @Mapping(target = "reviewedById", source = "report.reviewedBy.id")
    @Mapping(target = "investigationId", source = "investigationId")
    ReportDTO toDto(Report report, UUID investigationId);

    default ReportDTO toDto(Report report) {
        return toDto(report, null);
    }
}
