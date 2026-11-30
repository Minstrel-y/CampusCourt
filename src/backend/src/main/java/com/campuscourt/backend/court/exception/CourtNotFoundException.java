
package com.campuscourt.backend.court.exception;

public class CourtNotFoundException extends RuntimeException {

    public CourtNotFoundException(Long id) {
        super("场地不存在，ID：" + id);
    }
}
