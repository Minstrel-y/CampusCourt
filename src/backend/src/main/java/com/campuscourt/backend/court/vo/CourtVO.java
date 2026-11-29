
package com.campuscourt.backend.court.vo;

public record CourtVO(
        Long courtId,
        String courtName,
        String location,
        String status,
        String description
) {
}
