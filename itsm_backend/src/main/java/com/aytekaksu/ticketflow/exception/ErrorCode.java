package com.aytekaksu.ticketflow.exception;

import lombok.Getter;

@Getter
public enum ErrorCode {
    RESOURCE_NOT_FOUND("ITSM_DB_1001", "İstenen kaynak bulunamadı."),
    RESOURCE_ALREADY_EXISTS("ITSM_DB_1002", "Gönderilen kaynak zaten mevcut."),
    VALIDATION_ERROR("ITSM_VAL_1002", "Geçersiz veri formatı algılandı."),
    BUSINESS_RULE_VIOLATION("ITSM_BIZ_2001", "Bu işlem için yetkiniz bulunmamaktadır.");

    private final String code;
    private final String defaultMessage;

    ErrorCode(String code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }
}
